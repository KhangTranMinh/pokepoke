package com.khangtm.pokepoke.feature.favourite.impl.presentation.favourite

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khangtm.pokepoke.business.domain.favourite.RefreshFavouritesUseCase
import com.khangtm.pokepoke.business.domain.favourite.RemoveFavouriteUseCase
import com.khangtm.pokepoke.business.domain.pokemon.PokemonFormat
import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.core.navigation.Navigator
import com.khangtm.pokepoke.feature.auth.api.LoginNavKey
import com.khangtm.pokepoke.feature.details.api.DetailsNavKey
import com.khangtm.pokepoke.feature.favourite.impl.domain.FavouriteState
import com.khangtm.pokepoke.feature.favourite.impl.domain.ObserveFavouriteStateUseCase
import com.khangtm.pokepoke.ui.common.UiMessage
import com.khangtm.pokepoke.ui.common.toUiMessage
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
    private val refreshFavourites: RefreshFavouritesUseCase,
    private val removeFavourite: RemoveFavouriteUseCase,
    private val navigator: Navigator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FavouriteUiState())
    val uiState: StateFlow<FavouriteUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    /** What the cache says (from [observeFavouriteState]); the server's refresh result is laid over it by [render]. */
    private var observed: FavouriteContent = FavouriteContent.Loading
    private var wasLoggedIn = false

    /** The first refresh since signing in has finished (either way): until then an empty cache is "loading", not "empty". */
    private var hasRefreshed = false

    /** The last refresh failed while there was nothing to show: [FavouriteContent.Error] instead of Empty. */
    private var refreshFailure: AppError? = null

    /** The last refresh failed for lack of network while the cached list is shown. */
    private var offline = false

    init {
        observe()
    }

    fun onAction(action: FavouriteUiAction) {
        when (action) {
            FavouriteUiAction.Login -> navigator.execute(NavRequest.Push(LoginNavKey(pending = null)))
            FavouriteUiAction.Retry -> {
                observed = FavouriteContent.Loading
                refreshFailure = null
                hasRefreshed = false
                render()
                observe()
                refresh()
            }
            FavouriteUiAction.Refresh -> refresh()
            is FavouriteUiAction.OpenDetails -> openDetails(action.pokemonId)
            is FavouriteUiAction.Remove -> remove(action.pokemonId)
            FavouriteUiAction.MessageShown -> _uiState.update { it.copy(message = null) }
        }
    }

    private fun observe() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            observeFavouriteState().collect { result ->
                observed = when (result) {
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
                if (observed == FavouriteContent.LoggedOut) signedOut()
                render()
                // Every time the tab turns into "signed in" the server's list is fetched again.
                if ((observed is FavouriteContent.Items || observed == FavouriteContent.Empty) && !wasLoggedIn) {
                    wasLoggedIn = true
                    refresh()
                }
            }
        }
    }

    private fun signedOut() {
        wasLoggedIn = false
        hasRefreshed = false
        refreshFailure = null
        offline = false
    }

    private fun refresh() {
        if (_uiState.value.isRefreshing) return
        refreshFailure = null
        _uiState.update { it.copy(isRefreshing = true) }
        render()
        viewModelScope.launch {
            when (val result = refreshFavourites()) {
                is AppResult.Success -> offline = false
                is AppResult.Failure -> onRefreshFailed(result.error)
            }
            hasRefreshed = true
            _uiState.update { it.copy(isRefreshing = false) }
            render()
        }
    }

    private fun onRefreshFailed(error: AppError) {
        if (observed is FavouriteContent.Items) {
            // The cached list stays: no network is told by the banner, anything else by a snackbar.
            if (error == AppError.NoConnection) {
                offline = true
            } else {
                _uiState.update { it.copy(message = UiMessage(R.string.favourite_sync_error)) }
            }
        } else {
            refreshFailure = error
        }
    }

    /** Lays the refresh state over the cached content and publishes it. Does not touch `message`. */
    private fun render() {
        val failure = refreshFailure
        val content = when {
            observed == FavouriteContent.Empty && failure != null -> FavouriteContent.Error(failure)
            observed == FavouriteContent.Empty && !hasRefreshed -> FavouriteContent.Loading
            else -> observed
        }
        _uiState.update { it.copy(content = content, isOffline = offline && observed is FavouriteContent.Items) }
    }

    private fun remove(pokemonId: Int) {
        // The name comes from the items on screen, read before the removal makes the list emit again.
        val name = (_uiState.value.content as? FavouriteContent.Items)
            ?.items?.firstOrNull { it.id == pokemonId }?.name
        viewModelScope.launch {
            val message = when (val result = removeFavourite(pokemonId)) {
                is AppResult.Success -> UiMessage(
                    R.string.favourite_removed,
                    listOf(name?.let(PokemonFormat::displayName).orEmpty()),
                )
                is AppResult.Failure -> result.error.toUiMessage()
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
