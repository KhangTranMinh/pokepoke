package com.khangtm.pokepoke.feature.favourite.impl.presentation.favourite

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khangtm.pokepoke.business.domain.favourite.RemoveFavouriteUseCase
import com.khangtm.pokepoke.business.domain.pokemon.PokemonFormat
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.core.navigation.Navigator
import com.khangtm.pokepoke.feature.auth.api.LoginNavKey
import com.khangtm.pokepoke.feature.details.api.DetailsNavKey
import com.khangtm.pokepoke.feature.favourite.impl.domain.FavouriteState
import com.khangtm.pokepoke.feature.favourite.impl.domain.ObserveFavouriteStateUseCase
import com.khangtm.pokepoke.ui.common.UiMessage
import com.khangtm.pokepoke.ui.translation.R
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class FavouriteViewModel @Inject constructor(
    private val observeFavouriteState: ObserveFavouriteStateUseCase,
    private val removeFavourite: RemoveFavouriteUseCase,
    private val navigator: Navigator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FavouriteUiState())
    val uiState: StateFlow<FavouriteUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    init {
        observe()
    }

    fun onAction(action: FavouriteUiAction) {
        when (action) {
            FavouriteUiAction.Login -> navigator.execute(NavRequest.Push(LoginNavKey(pending = null)))
            FavouriteUiAction.Retry -> {
                _uiState.update { it.copy(content = FavouriteContent.Loading) }
                observe()
            }
            is FavouriteUiAction.OpenDetails -> openDetails(action.pokemonId)
            is FavouriteUiAction.Remove -> remove(action.pokemonId)
            FavouriteUiAction.MessageShown -> _uiState.update { it.copy(message = null) }
        }
    }

    private fun observe() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            observeFavouriteState().collect { result ->
                val content = when (result) {
                    is AppResult.Failure -> FavouriteContent.Error(result.error)
                    is AppResult.Success -> when (val state = result.value) {
                        FavouriteState.LoggedOut -> FavouriteContent.LoggedOut
                        is FavouriteState.Items ->
                            if (state.items.isEmpty()) {
                                FavouriteContent.Empty
                            } else {
                                FavouriteContent.Items(state.items.map { it.pokemon })
                            }
                    }
                }
                _uiState.update { it.copy(content = content) }
            }
        }
    }

    private fun remove(pokemonId: Int) {
        // The name comes from the items on screen, read before the removal makes the list emit again.
        val name = (_uiState.value.content as? FavouriteContent.Items)
            ?.items?.firstOrNull { it.id == pokemonId }?.name
        viewModelScope.launch {
            val message = when (removeFavourite(pokemonId)) {
                is AppResult.Success -> UiMessage(
                    R.string.favourite_removed,
                    listOf(name?.let(PokemonFormat::displayName).orEmpty()),
                )
                is AppResult.Failure -> UiMessage(R.string.favourite_remove_error)
            }
            _uiState.update { it.copy(message = message) }
        }
    }

    private fun openDetails(pokemonId: Int) {
        val key = DetailsNavKey(pokemonId)
        // In list-detail mode a second tap swaps the detail pane instead of stacking another one.
        navigator.execute(
            if (navigator.backStack.lastOrNull() is DetailsNavKey) NavRequest.ReplaceTop(key) else NavRequest.Push(key),
        )
    }
}
