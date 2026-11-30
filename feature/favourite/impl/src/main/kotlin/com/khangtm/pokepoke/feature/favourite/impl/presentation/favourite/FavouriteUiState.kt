package com.khangtm.pokepoke.feature.favourite.impl.presentation.favourite

import com.khangtm.pokepoke.business.domain.pokemon.PokemonSummary
import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.ui.common.UiMessage

internal sealed interface FavouriteUiState {
    data object Loading : FavouriteUiState
    data object LoggedOut : FavouriteUiState
    data object Empty : FavouriteUiState
    data class Content(val items: List<PokemonSummary>, val message: UiMessage? = null) : FavouriteUiState
    data class Error(val error: AppError) : FavouriteUiState
}
