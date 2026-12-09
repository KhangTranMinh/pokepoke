package com.khangtm.pokepoke.feature.favourite.impl.presentation.favourite

internal sealed interface FavouriteUiAction {
    data object Login : FavouriteUiAction
    data object Retry : FavouriteUiAction
    data object Refresh : FavouriteUiAction
    data class OpenDetails(val pokemonId: Int) : FavouriteUiAction
    data class Remove(val pokemonId: Int) : FavouriteUiAction
    data object MessageShown : FavouriteUiAction
}
