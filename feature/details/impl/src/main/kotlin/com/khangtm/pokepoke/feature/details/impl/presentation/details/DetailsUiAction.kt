package com.khangtm.pokepoke.feature.details.impl.presentation.details

internal sealed interface DetailsUiAction {
    data object Retry : DetailsUiAction
    data object Back : DetailsUiAction
    data object ToggleFavourite : DetailsUiAction

    /** The id of the Pokémon on screen is ignored; another id opens its Details. */
    data class OpenEvolution(val pokemonId: Int) : DetailsUiAction
    data object MessageShown : DetailsUiAction
}
