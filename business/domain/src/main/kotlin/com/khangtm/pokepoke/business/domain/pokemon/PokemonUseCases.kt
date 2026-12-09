package com.khangtm.pokepoke.business.domain.pokemon

import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.common.DataSnapshot
import kotlinx.coroutines.flow.Flow

const val POKEMON_PAGE_SIZE = 20

/** Maximum number of search results (the backend allows 1..50). */
const val POKEMON_SEARCH_LIMIT = 20

/** [visibleCount] is how many items from the start of the list can be shown now. */
data class PageResult(val visibleCount: Int, val isOffline: Boolean, val endReached: Boolean)

sealed interface SearchOutcome {
    /** [items] is never empty: in server rank order online, in id order offline. */
    data class Found(val items: List<PokemonSummary>, val isOffline: Boolean) : SearchOutcome
    data object NotFound : SearchOutcome
}

fun interface ObservePokemonListUseCase {
    operator fun invoke(limit: Int): Flow<AppResult<List<PokemonSummary>>>
}

fun interface LoadPokemonPageUseCase {
    suspend operator fun invoke(offset: Int): AppResult<PageResult>
}

fun interface SearchPokemonUseCase {
    suspend operator fun invoke(query: String): AppResult<SearchOutcome>
}

fun interface ObservePokemonDetailUseCase {
    operator fun invoke(id: Int): Flow<AppResult<DataSnapshot<PokemonDetail>>>
}
