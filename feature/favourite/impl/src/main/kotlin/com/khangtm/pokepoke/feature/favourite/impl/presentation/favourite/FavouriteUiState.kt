package com.khangtm.pokepoke.feature.favourite.impl.presentation.favourite

import com.khangtm.pokepoke.business.domain.pokemon.PokemonSummary
import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.ui.common.UiMessage

/**
 * `message` is separate from `content` so a snackbar survives content changes (e.g. removing the last item).
 * [isRefreshing]: a refresh from the server is running (the pull-to-refresh indicator). [isOffline]: the last refresh
 * failed for lack of network and [FavouriteContent.Items] is the cached list (shows the offline banner).
 */
internal data class FavouriteUiState(
    val content: FavouriteContent = FavouriteContent.Loading,
    val isRefreshing: Boolean = false,
    val isOffline: Boolean = false,
    val message: UiMessage? = null,
)

internal sealed interface FavouriteContent {
    data object Loading : FavouriteContent
    data object LoggedOut : FavouriteContent
    data object Empty : FavouriteContent
    data class Items(val items: List<PokemonSummary>) : FavouriteContent
    data class Error(val error: AppError) : FavouriteContent
}
