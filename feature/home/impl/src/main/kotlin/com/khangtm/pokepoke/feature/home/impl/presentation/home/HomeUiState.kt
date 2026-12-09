package com.khangtm.pokepoke.feature.home.impl.presentation.home

import com.khangtm.pokepoke.business.domain.pokemon.PokemonSummary
import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.ui.common.LoadMoreState
import com.khangtm.pokepoke.ui.common.UiMessage

internal data class HomeUiState(
    val items: List<PokemonSummary> = emptyList(),
    val initialLoad: InitialLoad = InitialLoad.Loading,
    val loadMore: LoadMoreState = LoadMoreState.Idle,
    val isOffline: Boolean = false,
    val isRefreshing: Boolean = false,
    val search: SearchUiState = SearchUiState(),
    val message: UiMessage? = null,
)

internal sealed interface InitialLoad {
    data object Loading : InitialLoad
    data object Done : InitialLoad
    data class Error(val error: AppError) : InitialLoad
}

internal data class SearchUiState(
    val query: String = "",
    val isActive: Boolean = false,
    val result: SearchResult = SearchResult.Idle,
) {
    /** Results read from the cache because there is no network: the screen shows the offline banner. */
    val isOfflineResult: Boolean get() = isActive && (result as? SearchResult.Found)?.isOffline == true
}

internal sealed interface SearchResult {
    data object Idle : SearchResult
    data object Loading : SearchResult
    data class Found(val items: List<PokemonSummary>, val isOffline: Boolean) : SearchResult
    data object NotFound : SearchResult
    data class Error(val error: AppError) : SearchResult
}
