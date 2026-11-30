package com.khangtm.pokepoke.feature.favourite.impl.presentation.favourite

import com.khangtm.pokepoke.business.domain.pokemon.PokemonSummary
import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.ui.common.UiMessage

/** `message` is separate from `content` so a snackbar survives content changes (e.g. removing the last item). */
internal data class FavouriteUiState(
    val content: FavouriteContent = FavouriteContent.Loading,
    val message: UiMessage? = null,
)

internal sealed interface FavouriteContent {
    data object Loading : FavouriteContent
    data object LoggedOut : FavouriteContent
    data object Empty : FavouriteContent
    data class Items(val items: List<PokemonSummary>) : FavouriteContent
    data class Error(val error: AppError) : FavouriteContent
}
