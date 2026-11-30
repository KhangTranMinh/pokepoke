package com.khangtm.pokepoke.feature.home.impl.presentation.home

internal sealed interface HomeUiAction {
    /** Retry the initial load. */
    data object Retry : HomeUiAction

    /** Pull to refresh. */
    data object Refresh : HomeUiAction

    data object ReachEnd : HomeUiAction
    data object RetryLoadMore : HomeUiAction
    data class QueryChanged(val query: String) : HomeUiAction
    data object SubmitSearch : HomeUiAction
    data object ClearSearch : HomeUiAction
    data class OpenDetails(val pokemonId: Int) : HomeUiAction
    data object MessageShown : HomeUiAction
}
