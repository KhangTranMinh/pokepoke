package com.khangtm.pokepoke.business.data.favourite

import com.khangtm.pokepoke.business.data.favourite.db.FavouriteDao
import com.khangtm.pokepoke.business.data.pokemon.db.PokemonDao
import com.khangtm.pokepoke.business.data.pokemon.toEntity
import com.khangtm.pokepoke.business.data.pokemon.toSummary
import com.khangtm.pokepoke.business.domain.favourite.FavouriteEntry
import com.khangtm.pokepoke.business.domain.favourite.FavouriteRepository
import com.khangtm.pokepoke.core.common.DataError
import com.khangtm.pokepoke.core.common.DataResult
import com.khangtm.pokepoke.core.common.IoDispatcher
import com.khangtm.pokepoke.core.common.asDataResult
import com.khangtm.pokepoke.core.common.dataResultOf
import com.khangtm.pokepoke.core.common.flatMap
import com.khangtm.pokepoke.core.common.map
import com.khangtm.pokepoke.core.connectivity.NetworkMonitor
import com.khangtm.pokepoke.core.network.HttpErrorCodeParser
import com.khangtm.pokepoke.core.network.toNetworkDataError
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.DateTimeException
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject

/**
 * [FavouriteRepository]: the backend is the source of truth, Room is a cache of it (T25d). The API and the DAOs are the
 * data sources; this class is the only place that catches exceptions.
 *
 * [pokemonDao] is the Pokémon cache (a data source, not another repository): [refresh] stores each favourite's summary
 * there so the list can show it without a Details visit.
 */
internal class FavouriteRepositoryImpl @Inject constructor(
    private val api: FavouriteApi,
    private val dao: FavouriteDao,
    private val pokemonDao: PokemonDao,
    private val networkMonitor: NetworkMonitor,
    private val errorCodeParser: HttpErrorCodeParser,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : FavouriteRepository {

    /** One change at a time: a refresh must not overwrite a change that is still on its way to the server. */
    private val syncLock = Mutex()

    private val refreshLock = Any()
    private var inFlight: InFlightRefresh? = null

    /** A running refresh and the session it belongs to: a call of a later session must not share it. */
    private class InFlightRefresh(val generation: Int, val result: CompletableDeferred<DataResult<Unit>>)

    /** Bumped by [clear]: a refresh that started before it must not write the old user's list back. */
    private val sessionGeneration = AtomicInteger()

    /** Creating a Room flow can already throw (closed database), so it is created inside the collected flow. */
    private fun <T> readFlow(source: () -> Flow<T>): Flow<DataResult<T>> =
        flow { emitAll(source()) }.flowOn(ioDispatcher).asDataResult { DataError.Local.Read(it) }

    private suspend inline fun <T> write(crossinline block: suspend () -> T): DataResult<T> =
        dataResultOf({ DataError.Local.Write(it) }) { withContext(ioDispatcher) { block() } }

    /** `addedAt` that is not an ISO-8601 instant is a parse error like a malformed body. */
    private fun Throwable.toRequestError(): DataError =
        if (this is DateTimeException) DataError.Network.Parse(this) else toNetworkDataError(errorCodeParser)

    private fun noConnection(): DataResult.Failure = DataResult.Failure(DataError.Network.NoConnection)

    override fun observeFavourites(): Flow<DataResult<List<FavouriteEntry>>> =
        readFlow { dao.observeAll().map { list -> list.map { it.toModel() } } }

    override fun observeIsFavourite(pokemonId: Int): Flow<DataResult<Boolean>> =
        readFlow { dao.observeExists(pokemonId) }

    /**
     * One request for the list at a time (T25f): a call that arrives while a refresh is running waits for it and returns
     * the same result instead of sending `GET v1/me/favourites` again; the next call after it finishes starts a new one.
     */
    override suspend fun refresh(): DataResult<Unit> {
        val generation = sessionGeneration.get()
        val mine = InFlightRefresh(generation, CompletableDeferred())
        // Only a refresh of the same session is shared: one that started before a logout discards its result, so a
        // login after it must send its own request, or the new session would be left with an empty list.
        val running = synchronized(refreshLock) {
            inFlight?.takeIf { it.generation == generation } ?: run { inFlight = mine; null }
        }
        if (running != null) return running.result.await()
        // Not cancellable: callers share this result, so one of them leaving must not fail the others.
        return withContext(NonCancellable) {
            val result = doRefresh(generation)
            synchronized(refreshLock) { if (inFlight === mine) inFlight = null }
            mine.result.complete(result)
            result
        }
    }

    private suspend fun doRefresh(generation: Int): DataResult<Unit> {
        if (!networkMonitor.isOnlineNow()) return noConnection()
        return syncLock.withLock {
            dataResultOf({ it.toRequestError() }) {
                withContext(ioDispatcher) {
                    val items = api.list().items
                    items.map { it.pokemon.toSummary().toEntity() } to items.map { it.toEntity() }
                }
            }.flatMap { (pokemon, favourites) ->
                // The user logged out while this refresh was waiting: the cache was cleared, the list is not theirs any more.
                if (generation != sessionGeneration.get()) return@flatMap DataResult.Success(Unit)
                // Two databases, so two transactions: summaries first, so the list never has a favourite without its Pokémon.
                write {
                    pokemonDao.saveSummaries(pokemon)
                    dao.replaceAll(favourites)
                }
            }
        }
    }

    override suspend fun toggle(pokemonId: Int): DataResult<Boolean> {
        if (!networkMonitor.isOnlineNow()) return noConnection()
        // Not cancellable: a change that is already in the cache must reach the server, or be undone.
        return withContext(NonCancellable) {
            syncLock.withLock {
                write { dao.find(pokemonId) to dao.toggle(pokemonId, System.currentTimeMillis()) }
                    .flatMap { (previous, added) ->
                        sync(
                            call = { if (added) api.add(pokemonId) else api.remove(pokemonId) },
                            undo = { if (previous != null) dao.put(previous) else dao.remove(pokemonId) },
                        ).map { added }
                    }
            }
        }
    }

    override suspend fun remove(pokemonId: Int): DataResult<Unit> {
        if (!networkMonitor.isOnlineNow()) return noConnection()
        return withContext(NonCancellable) {
            syncLock.withLock {
                write { dao.find(pokemonId).also { dao.remove(pokemonId) } }
                    .flatMap { previous ->
                        sync(
                            call = { api.remove(pokemonId) },
                            undo = { if (previous != null) dao.put(previous) },
                        )
                    }
            }
        }
    }

    /**
     * Sends the change the cache already shows. A server error undoes it with [undo] (an undo that fails is left for the
     * next [refresh]), except `401`: the session is gone and the logout clears the cache, so nothing is put back.
     */
    private suspend fun sync(call: suspend () -> Unit, undo: suspend () -> Unit): DataResult<Unit> {
        val result = dataResultOf({ it.toRequestError() }) { withContext(ioDispatcher) { call() } }
        val error = (result as? DataResult.Failure)?.error
        if (error != null && !(error is DataError.Network.Http && error.code == HTTP_UNAUTHORIZED)) {
            write { undo() }
        }
        return result
    }

    /** Waits for a refresh / change that is on its way, so it cannot write the user's data back after the logout cleared it. */
    override suspend fun clear(): DataResult<Unit> {
        sessionGeneration.incrementAndGet()
        return syncLock.withLock { write { dao.clear() } }
    }

    private companion object {
        const val HTTP_UNAUTHORIZED = 401
    }
}
