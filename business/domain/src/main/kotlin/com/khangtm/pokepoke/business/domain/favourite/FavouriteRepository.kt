package com.khangtm.pokepoke.business.domain.favourite

import com.khangtm.pokepoke.core.common.DataResult
import kotlinx.coroutines.flow.Flow

/**
 * Implemented in `:business:data`. Every function returns a [DataResult].
 *
 * The server is the source of truth; the local storage is a cache of it (T25d): [observeFavourites] /
 * [observeIsFavourite] read the cache, [refresh] pulls the server's list into it, and [toggle] / [remove] change the
 * cache first, then the server, and undo the cache when the server refuses.
 */
interface FavouriteRepository {
    /** Newest first. */
    fun observeFavourites(): Flow<DataResult<List<FavouriteEntry>>>

    fun observeIsFavourite(pokemonId: Int): Flow<DataResult<Boolean>>

    /**
     * Replaces the cache with the server's favourites (and keeps their Pokémon summaries for the list). Offline →
     * `Failure(Network.NoConnection)` at once; any failure leaves the cache unchanged.
     */
    suspend fun refresh(): DataResult<Unit>

    /**
     * Optimistic: offline → `Failure(Network.NoConnection)` with no change; otherwise the cache changes first, then the
     * server (`PUT` / `DELETE`); a server error undoes the cache and is returned. Returns the new state (`true` = just added).
     */
    suspend fun toggle(pokemonId: Int): DataResult<Boolean>

    /** Same rules as [toggle]. */
    suspend fun remove(pokemonId: Int): DataResult<Unit>

    /** Local only (logout / `401`): the server keeps the favourites. */
    suspend fun clear(): DataResult<Unit>
}
