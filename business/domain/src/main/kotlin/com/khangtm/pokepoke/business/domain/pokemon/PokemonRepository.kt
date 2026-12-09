package com.khangtm.pokepoke.business.domain.pokemon

import com.khangtm.pokepoke.core.common.DataResult
import kotlinx.coroutines.flow.Flow

/**
 * Pokémon repository (single source of truth). `observe*` only reads local data, `refresh*` calls the network and
 * then saves (one-shot, layers.md §1.2). Every function returns a [DataResult] and never throws.
 * "No data" when observing a single record is `Failure(DataError.NotFound)`.
 * There is no public `save*`: how data is stored (merge rules) is the job of `:business:data`.
 */
interface PokemonRepository {
    /** Pokémon that have a list position, ordered by position, at most [limit] (empty when nothing is stored yet). */
    fun observeList(limit: Int): Flow<DataResult<List<PokemonSummary>>>

    /** Null = no page has ever been saved. */
    fun observeTotalCount(): Flow<DataResult<Int?>>

    fun observeDetail(id: Int): Flow<DataResult<PokemonDetail>>

    /**
     * Offline search over the stored Pokémon: [query] (normalized: trim, lowercase) is part of the name, or all digits
     * and equal to the id. Ordered by id, at most [limit]; empty when nothing matches.
     */
    fun observeSearchLocal(query: String, limit: Int): Flow<DataResult<List<PokemonSummary>>>

    /** Keeps the order of [ids]; ids missing from storage are skipped. */
    fun observeSummaries(ids: List<Int>): Flow<DataResult<List<PokemonSummary>>>

    /**
     * Fetches page `[offset, offset + limit)` from the API and saves it (list position `offset + index`, updates the
     * total count, never touches detail).
     */
    suspend fun refreshPage(offset: Int, limit: Int): DataResult<Unit>

    /**
     * [query] is normalized. Fuzzy search on the server: saves the summary of every result (keeps list positions,
     * never touches detail) and returns the ids in the server's rank order (empty = nothing found). Read them with
     * [observeSummaries].
     */
    suspend fun refreshSearch(query: String): DataResult<List<Int>>

    /** Fetches the merged detail (one request) and saves summary + detail in one transaction. */
    suspend fun refreshDetail(id: Int): DataResult<Unit>
}
