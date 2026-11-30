package com.khangtm.pokepoke.feature.details.impl.presentation.details

import com.khangtm.pokepoke.business.domain.pokemon.PokemonDetail
import com.khangtm.pokepoke.ui.common.LoadState
import com.khangtm.pokepoke.ui.common.UiMessage

/** `message` is separate from `content`, so the snackbar of a toggle survives a reload of the content. */
internal data class DetailsUiState(
    val content: LoadState<PokemonDetail> = LoadState.Loading,
    val isFavourite: Boolean = false,
    val message: UiMessage? = null,
)
