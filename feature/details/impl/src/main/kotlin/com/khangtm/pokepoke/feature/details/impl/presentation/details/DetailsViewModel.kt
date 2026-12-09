package com.khangtm.pokepoke.feature.details.impl.presentation.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khangtm.pokepoke.business.domain.favourite.ObserveIsFavouriteUseCase
import com.khangtm.pokepoke.business.domain.favourite.ToggleFavouriteUseCase
import com.khangtm.pokepoke.business.domain.pokemon.ObservePokemonDetailUseCase
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.core.navigation.Navigator
import com.khangtm.pokepoke.feature.details.api.DetailsNavKey
import com.khangtm.pokepoke.ui.common.LoadState
import com.khangtm.pokepoke.ui.common.UiMessage
import com.khangtm.pokepoke.ui.common.toUiMessage
import com.khangtm.pokepoke.ui.common.toLoadState
import com.khangtm.pokepoke.ui.translation.R
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = DetailsViewModel.Factory::class)
internal class DetailsViewModel @AssistedInject constructor(
    private val observePokemonDetail: ObservePokemonDetailUseCase,
    private val observeIsFavourite: ObserveIsFavouriteUseCase,
    private val toggleFavourite: ToggleFavouriteUseCase,
    private val navigator: Navigator,
    @Assisted private val pokemonId: Int,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(pokemonId: Int): DetailsViewModel
    }

    private val _uiState = MutableStateFlow(DetailsUiState())
    val uiState: StateFlow<DetailsUiState> = _uiState.asStateFlow()

    /** Each new value subscribes to the detail again (Retry). */
    private val retryTrigger = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            retryTrigger
                .flatMapLatest {
                    observePokemonDetail(pokemonId)
                        .map { it.toLoadState() }
                        .onStart { emit(LoadState.Loading) }
                }
                .collect { content -> _uiState.update { it.copy(content = content) } }
        }
        viewModelScope.launch {
            observeIsFavourite(pokemonId).collect { result ->
                // A failure to read the flag is not worth a message: the heart just shows "not favourite".
                val isFavourite = (result as? AppResult.Success)?.value ?: false
                _uiState.update { it.copy(isFavourite = isFavourite) }
            }
        }
    }

    fun onAction(action: DetailsUiAction) {
        when (action) {
            DetailsUiAction.Retry -> retryTrigger.update { it + 1 }
            DetailsUiAction.Back -> navigator.goBack()
            DetailsUiAction.ToggleFavourite -> toggle()
            is DetailsUiAction.OpenEvolution ->
                if (action.pokemonId != pokemonId) navigator.execute(NavRequest.Push(DetailsNavKey(action.pokemonId)))
            DetailsUiAction.MessageShown -> _uiState.update { it.copy(message = null) }
        }
    }

    private fun toggle() {
        viewModelScope.launch {
            val message = when (val result = toggleFavourite(pokemonId)) {
                is AppResult.Success ->
                    UiMessage(if (result.value) R.string.details_added_favourite else R.string.details_removed_favourite)
                is AppResult.Failure -> result.error.toUiMessage()
            }
            _uiState.update { it.copy(message = message) }
        }
    }
}
