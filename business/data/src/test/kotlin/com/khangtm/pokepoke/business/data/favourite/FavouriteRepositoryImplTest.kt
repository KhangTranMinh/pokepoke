package com.khangtm.pokepoke.business.data.favourite

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.khangtm.pokepoke.business.data.favourite.db.FavouriteDatabase
import com.khangtm.pokepoke.business.data.network.BackendErrorCodeParser
import com.khangtm.pokepoke.business.data.pokemon.PokemonJsonSamples
import com.khangtm.pokepoke.business.data.pokemon.createInMemoryDatabase
import com.khangtm.pokepoke.business.data.pokemon.db.PokemonDatabase
import com.khangtm.pokepoke.business.domain.pokemon.PokemonFixtures
import com.khangtm.pokepoke.business.domain.favourite.FavouriteEntry
import com.khangtm.pokepoke.core.common.DataError
import com.khangtm.pokepoke.core.common.DataResult
import com.khangtm.pokepoke.core.connectivity.FakeNetworkMonitor
import com.khangtm.pokepoke.core.network.create
import com.khangtm.pokepoke.core.network.createTestApiServiceFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.QueueDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class FavouriteRepositoryImplTest {

    private lateinit var database: FavouriteDatabase
    private lateinit var pokemonDatabase: PokemonDatabase
    private lateinit var server: MockWebServer
    private lateinit var repository: FavouriteRepositoryImpl
    private val monitor = FakeNetworkMonitor(online = true)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            FavouriteDatabase::class.java,
        ).allowMainThreadQueries().build()
        pokemonDatabase = createInMemoryDatabase()
        // Without a queued response the backend answers 204, which is what PUT / DELETE get on success.
        server = MockWebServer().apply {
            dispatcher = QueueDispatcher().apply { setFailFast(MockResponse.Builder().code(204).build()) }
            start()
        }
        val api = createTestApiServiceFactory(server.url("/").toString()).create<FavouriteApi>()
        repository = FavouriteRepositoryImpl(
            api,
            database.favouriteDao(),
            pokemonDatabase.pokemonDao(),
            monitor,
            BackendErrorCodeParser(),
            UnconfinedTestDispatcher(),
        )
    }

    @After
    fun tearDown() {
        database.close()
        pokemonDatabase.close()
        server.close()
    }

    private fun respond(code: Int, body: String = "") {
        server.enqueue(MockResponse.Builder().code(code).body(body).build())
    }

    private fun error(code: Int, errorCode: String) =
        respond(code, """{"error":{"code":"$errorCode","message":"x","requestId":"r1"}}""")

    private fun requests() = generateSequence { server.takeRequest(timeout = 0, unit = java.util.concurrent.TimeUnit.MILLISECONDS) }
        .map { it.method + " " + it.url.encodedPath }.toList()

    private fun <T> DataResult<T>.value(): T = when (this) {
        is DataResult.Success -> value
        is DataResult.Failure -> throw AssertionError("Expected Success but was $error")
    }

    private suspend fun ids(): List<Int> = repository.observeFavourites().first().value().map { it.pokemonId }

    /** `added_at` is the wall clock in milliseconds, so wait a little to get distinct values. */
    private suspend fun add(id: Int) {
        assertEquals(DataResult.Success(true), repository.toggle(id))
        Thread.sleep(3)
    }

    @Test
    fun `nothing stored gives an empty list and not favourite`() = runTest {
        assertEquals(DataResult.Success(emptyList<FavouriteEntry>()), repository.observeFavourites().first())
        assertEquals(DataResult.Success(false), repository.observeIsFavourite(1).first())
    }

    @Test
    fun `favourites come newest first with the time they were added`() = runTest {
        val before = System.currentTimeMillis()
        add(25)
        add(1)
        add(133)
        val entries = repository.observeFavourites().first().value()
        assertEquals(listOf(133, 1, 25), entries.map { it.pokemonId })
        assertTrue(entries.all { it.addedAtEpochMillis >= before })
        assertTrue(entries[0].addedAtEpochMillis > entries[1].addedAtEpochMillis)
        assertTrue(entries[1].addedAtEpochMillis > entries[2].addedAtEpochMillis)
    }

    @Test
    fun `toggle returns the new state`() = runTest {
        assertEquals(DataResult.Success(true), repository.toggle(25))
        assertEquals(DataResult.Success(false), repository.toggle(25))
    }

    @Test
    fun `toggling twice restores the original state`() = runTest {
        add(1)
        add(2)
        val before = ids()
        repository.toggle(3)
        repository.toggle(3)
        assertEquals(before, ids())
        assertEquals(DataResult.Success(false), repository.observeIsFavourite(3).first())
    }

    @Test
    fun `toggling an existing favourite removes it`() = runTest {
        add(1)
        add(2)
        repository.toggle(1)
        assertEquals(listOf(2), ids())
    }

    @Test
    fun `remove deletes one favourite and ignores a missing one`() = runTest {
        add(1)
        add(2)
        assertEquals(DataResult.Success(Unit), repository.remove(1))
        assertEquals(DataResult.Success(Unit), repository.remove(99))
        assertEquals(listOf(2), ids())
    }

    @Test
    fun `clear removes everything`() = runTest {
        add(1)
        add(2)
        assertEquals(DataResult.Success(Unit), repository.clear())
        assertEquals(emptyList<Int>(), ids())
        assertEquals(DataResult.Success(Unit), repository.clear())
    }

    @Test
    fun `observeIsFavourite follows toggle`() = runTest {
        repository.observeIsFavourite(7).test {
            assertEquals(DataResult.Success(false), awaitItem())
            repository.toggle(7)
            assertEquals(DataResult.Success(true), awaitItem())
            repository.remove(7)
            assertEquals(DataResult.Success(false), awaitItem())
        }
    }

    @Test
    fun `observeFavourites follows changes`() = runTest {
        repository.observeFavourites().test {
            assertEquals(emptyList<Int>(), awaitItem().value().map { it.pokemonId })
            repository.toggle(4)
            assertEquals(listOf(4), awaitItem().value().map { it.pokemonId })
            repository.clear()
            assertEquals(emptyList<Int>(), awaitItem().value().map { it.pokemonId })
        }
    }

    @Test
    fun `a closed database reports Local Read from every observe function`() = runTest {
        database.close()
        listOf(
            repository.observeFavourites().first(),
            repository.observeIsFavourite(1).first(),
        ).forEach { result ->
            assertTrue("Expected Local.Read but was $result", result is DataResult.Failure && result.error is DataError.Local.Read)
        }
    }

    @Test
    fun `a closed database reports Local Write from every write function`() = runTest {
        database.close()
        listOf(repository.toggle(1), repository.remove(1), repository.clear()).forEach { result ->
            assertTrue("Expected Local.Write but was $result", result is DataResult.Failure && result.error is DataError.Local.Write)
        }
    }

    // --- Sync with the server (T25d) -----------------------------------------------------------------------

    private suspend fun cachedSummaries() =
        pokemonDatabase.pokemonDao().observeByIds(listOf(1, 25, 133)).first().map { it.id }.sorted()

    @Test
    fun `refresh replaces the table with the server list and keeps the server addedAt`() = runTest {
        add(133)
        server.takeRequest()
        respond(200, PokemonJsonSamples.text("backend_favourites.json"))

        assertEquals(DataResult.Success(Unit), repository.refresh())

        val entries = repository.observeFavourites().first().value()
        assertEquals(listOf(25, 1), entries.map { it.pokemonId })
        assertEquals(1_796_205_600_000L, entries[0].addedAtEpochMillis)
        assertEquals(1_796_112_000_500L, entries[1].addedAtEpochMillis)
        assertEquals("GET /v1/me/favourites", requests().single())
    }

    @Test
    fun `refresh saves the summaries into the pokemon cache without a list position`() = runTest {
        respond(200, PokemonJsonSamples.text("backend_favourites.json"))
        repository.refresh()

        assertEquals(listOf(1, 25), cachedSummaries())
        val pokemon = pokemonDatabase.pokemonDao().observeByIds(listOf(25)).first().single()
        assertEquals(PokemonFixtures.pikachu.name, pokemon.name)
        assertEquals(PokemonFixtures.pikachu.thumbnailUrl, pokemon.thumbnailUrl)
        assertNull(pokemon.listPosition)
        assertEquals(emptyList<Int>(), pokemonDatabase.pokemonDao().observeList(10).first().map { it.id })
    }

    @Test
    fun `refresh keeps the list position of a Pokemon that is already in the cache`() = runTest {
        pokemonDatabase.pokemonDao().saveList(listOf(PokemonFixtures.pikachu.let { com.khangtm.pokepoke.business.data.pokemon.db.PokemonEntity(it.id, "old", it.imageUrl, it.thumbnailUrl, null) }), offset = 3, totalCount = 10)
        respond(200, PokemonJsonSamples.text("backend_favourites.json"))
        repository.refresh()

        val row = pokemonDatabase.pokemonDao().observeByIds(listOf(25)).first().single()
        assertEquals(3, row.listPosition)
        assertEquals("pikachu", row.name)
    }

    @Test
    fun `refresh with an empty server list empties the table`() = runTest {
        add(1)
        respond(200, """{"items":[]}""")
        assertEquals(DataResult.Success(Unit), repository.refresh())
        assertEquals(emptyList<Int>(), ids())
    }

    @Test
    fun `refresh offline fails at once without a request and changes nothing`() = runTest {
        add(1)
        val before = server.requestCount
        monitor.online = false
        assertEquals(DataResult.Failure(DataError.Network.NoConnection), repository.refresh())
        assertEquals(before, server.requestCount)
        assertEquals(listOf(1), ids())
    }

    @Test
    fun `refresh errors keep the cache and map like every network error`() = runTest {
        add(1)
        error(429, "rate_limited")
        assertEquals(DataResult.Failure(DataError.Network.Http(429, "rate_limited")), repository.refresh())
        error(401, "unauthorized")
        assertEquals(DataResult.Failure(DataError.Network.Http(401, "unauthorized")), repository.refresh())
        respond(200, "not json")
        assertTrue((repository.refresh() as DataResult.Failure).error is DataError.Network.Parse)
        respond(200, """{"items":[{"pokemon":{"id":1,"name":"a","imageUrl":"u","thumbnailUrl":"t"},"addedAt":"yesterday"}]}""")
        assertTrue((repository.refresh() as DataResult.Failure).error is DataError.Network.Parse)
        assertEquals(listOf(1), ids())
        assertEquals(emptyList<Int>(), cachedSummaries())
    }

    @Test
    fun `refreshes that overlap send one request and share the result`() = runTest {
        server.enqueue(
            MockResponse.Builder().code(200).body(PokemonJsonSamples.text("backend_favourites.json"))
                .headersDelay(300, java.util.concurrent.TimeUnit.MILLISECONDS).build(),
        )

        val first = async { repository.refresh() }
        val second = async { repository.refresh() }

        assertEquals(DataResult.Success(Unit), first.await())
        assertEquals(DataResult.Success(Unit), second.await())
        assertEquals(1, server.requestCount)
        assertEquals(listOf(25, 1), ids())

        // Finished: the next call goes to the server again.
        respond(200, """{"items":[]}""")
        assertEquals(DataResult.Success(Unit), repository.refresh())
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `overlapping refreshes that fail all get the same failure`() = runTest {
        server.enqueue(
            MockResponse.Builder().code(500).headersDelay(300, java.util.concurrent.TimeUnit.MILLISECONDS).build(),
        )

        val results = listOf(async { repository.refresh() }, async { repository.refresh() }).awaitAll()

        assertEquals(1, server.requestCount)
        assertEquals(results[0], results[1])
        assertTrue(results[0] is DataResult.Failure)
    }

    @Test
    fun `a refresh that is running when the user logs out cannot bring the list back`() = runTest {
        add(1)
        server.takeRequest()
        server.enqueue(
            MockResponse.Builder().code(200).body(PokemonJsonSamples.text("backend_favourites.json"))
                .headersDelay(300, java.util.concurrent.TimeUnit.MILLISECONDS).build(),
        )

        val refresh = async { repository.refresh() }
        val clear = async { repository.clear() }
        refresh.await()
        clear.await()

        assertEquals(emptyList<Int>(), ids())
    }

    @Test
    fun `a refresh after the logout does not share the refresh of the old session and loads the new list`() = runTest {
        // Old session: its refresh is still waiting for the server when the user logs out and signs in again.
        server.enqueue(
            MockResponse.Builder().code(200).body("""{"items":[]}""")
                .headersDelay(300, java.util.concurrent.TimeUnit.MILLISECONDS).build(),
        )
        respond(200, PokemonJsonSamples.text("backend_favourites.json"))

        val oldRefresh = async { repository.refresh() }
        val clear = async { repository.clear() }
        val newRefresh = async { repository.refresh() }
        oldRefresh.await()
        clear.await()

        assertEquals(DataResult.Success(Unit), newRefresh.await())
        assertEquals(2, server.requestCount)
        assertEquals(listOf(25, 1), ids())
    }

    @Test
    fun `a refresh waiting behind a change when the user logs out cannot bring the list back`() = runTest {
        // A slow PUT holds the lock; the refresh and then the logout queue up behind it, and the logout has the last word.
        server.enqueue(
            MockResponse.Builder().code(204).headersDelay(300, java.util.concurrent.TimeUnit.MILLISECONDS).build(),
        )
        respond(200, PokemonJsonSamples.text("backend_favourites.json"))

        val toggle = async { repository.toggle(133) }
        val refresh = async { repository.refresh() }
        val clear = async { repository.clear() }
        toggle.await()
        clear.await()
        refresh.await()

        assertEquals(emptyList<Int>(), ids())
    }

    @Test
    fun `toggle adds to the cache then sends PUT`() = runTest {
        assertEquals(DataResult.Success(true), repository.toggle(25))
        assertEquals(listOf(25), ids())
        assertEquals(listOf("PUT /v1/me/favourites/25"), requests())
    }

    @Test
    fun `toggle of a favourite sends DELETE and removes it`() = runTest {
        add(25)
        server.takeRequest()
        assertEquals(DataResult.Success(false), repository.toggle(25))
        assertEquals(emptyList<Int>(), ids())
        assertEquals(listOf("DELETE /v1/me/favourites/25"), requests())
    }

    @Test
    fun `toggle that the server refuses is undone and returns the error`() = runTest {
        error(409, "favourite_limit_reached")
        assertEquals(DataResult.Failure(DataError.Network.Http(409, "favourite_limit_reached")), repository.toggle(25))
        assertEquals(emptyList<Int>(), ids())

        add(7)
        val addedAt = repository.observeFavourites().first().value().single().addedAtEpochMillis
        error(500, "internal_error")
        assertEquals(DataResult.Failure(DataError.Network.Http(500, "internal_error")), repository.toggle(7))
        assertEquals(listOf(FavouriteEntry(7, addedAt)), repository.observeFavourites().first().value())
    }

    @Test
    fun `toggle with a server 404 is undone and is NotFound`() = runTest {
        error(404, "pokemon_not_found")
        assertEquals(DataResult.Failure(DataError.NotFound), repository.toggle(99999))
        assertEquals(emptyList<Int>(), ids())
    }

    @Test
    fun `a 401 on toggle is returned and the optimistic change is not put back`() = runTest {
        add(7)
        error(401, "unauthorized")
        assertEquals(DataResult.Failure(DataError.Network.Http(401, "unauthorized")), repository.toggle(7))
        // The logout that follows a 401 clears the cache; nothing here may bring the favourite back.
        assertEquals(emptyList<Int>(), ids())
    }

    @Test
    fun `toggle and remove offline fail at once and change nothing`() = runTest {
        add(1)
        val before = server.requestCount
        monitor.online = false
        assertEquals(DataResult.Failure(DataError.Network.NoConnection), repository.toggle(1))
        assertEquals(DataResult.Failure(DataError.Network.NoConnection), repository.toggle(2))
        assertEquals(DataResult.Failure(DataError.Network.NoConnection), repository.remove(1))
        assertEquals(before, server.requestCount)
        assertEquals(listOf(1), ids())
    }

    @Test
    fun `remove sends DELETE and removes from the cache`() = runTest {
        add(1)
        add(2)
        server.takeRequest()
        server.takeRequest()
        assertEquals(DataResult.Success(Unit), repository.remove(1))
        assertEquals(listOf(2), ids())
        assertEquals(listOf("DELETE /v1/me/favourites/1"), requests())
    }

    @Test
    fun `remove that the server refuses puts the favourite back with its old time`() = runTest {
        add(1)
        add(2)
        val before = repository.observeFavourites().first().value()
        error(502, "upstream_unavailable")
        assertEquals(DataResult.Failure(DataError.Network.Http(502, "upstream_unavailable")), repository.remove(1))
        assertEquals(before, repository.observeFavourites().first().value())
    }

    @Test
    fun `an unreachable server on remove is undone and is a network error`() = runTest {
        add(1)
        server.close()
        val result = repository.remove(1)
        assertTrue("was $result", result is DataResult.Failure && result.error is DataError.Network)
        assertEquals(listOf(1), ids())
    }
}
