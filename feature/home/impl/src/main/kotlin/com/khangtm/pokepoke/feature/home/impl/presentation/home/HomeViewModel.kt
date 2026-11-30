package com.khangtm.pokepoke.feature.home.impl.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khangtm.pokepoke.business.domain.pokemon.LoadPokemonPageUseCase
import com.khangtm.pokepoke.business.domain.pokemon.ObservePokemonListUseCase
import com.khangtm.pokepoke.business.domain.pokemon.PageResult
import com.khangtm.pokepoke.business.domain.pokemon.SearchOutcome
import com.khangtm.pokepoke.business.domain.pokemon.SearchPokemonUseCase
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.core.navigation.Navigator
import com.khangtm.pokepoke.feature.details.api.DetailsNavKey
import com.khangtm.pokepoke.ui.common.LoadMoreState
import com.khangtm.pokepoke.ui.common.UiMessage
import com.khangtm.pokepoke.ui.common.toUiMessage
import com.khangtm.pokepoke.ui.translation.R
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class HomeViewModel @Inject constructor(
    private val observePokemonList: ObservePokemonListUseCase,
    private val loadPokemonPage: LoadPokemonPageUseCase,
    private val searchPokemon: SearchPokemonUseCase,
    private val navigator: Navigator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    /** How many items of the list are shown; raised only after the page is stored (plan.md §5.4). */
    private val visibleCount = MutableStateFlow(0)
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            visibleCount.flatMapLatest { observePokemonList(it) }.collect { result ->
                when (result) {
                    is AppResult.Success -> _uiState.update { it.copy(items = result.value) }
                    is AppResult.Failure -> _uiState.update { it.copy(message = result.error.toUiMessage()) }
                }
            }
        }
        loadInitial()
    }

    fun onAction(action: HomeUiAction) {
        when (action) {
            HomeUiAction.Retry -> loadInitial()
            HomeUiAction.Refresh -> refresh()
            HomeUiAction.ReachEnd -> {
                val state = _uiState.value
                val busy = state.loadMore == LoadMoreState.Loading || state.loadMore == LoadMoreState.EndReached
                if (!busy && state.initialLoad == InitialLoad.Done) loadMore()
            }
            HomeUiAction.RetryLoadMore -> loadMore()
            is HomeUiAction.QueryChanged -> onQueryChanged(action.query)
            HomeUiAction.SubmitSearch -> submitSearch()
            HomeUiAction.ClearSearch -> clearSearch()
            is HomeUiAction.OpenDetails -> openDetails(action.pokemonId)
            HomeUiAction.MessageShown -> _uiState.update { it.copy(message = null) }
        }
    }

    private fun apply(page: PageResult) {
        visibleCount.value = page.visibleCount
        _uiState.update {
            it.copy(
                isOffline = page.isOffline,
                loadMore = if (page.endReached) LoadMoreState.EndReached else LoadMoreState.Idle,
            )
        }
    }

    private fun loadInitial() {
        _uiState.update { it.copy(initialLoad = InitialLoad.Loading) }
        viewModelScope.launch {
            when (val result = loadPokemonPage(0)) {
                is AppResult.Success -> {
                    apply(result.value)
                    _uiState.update { it.copy(initialLoad = InitialLoad.Done) }
                }
                is AppResult.Failure -> _uiState.update { it.copy(initialLoad = InitialLoad.Error(result.error)) }
            }
        }
    }

    private fun refresh() {
        if (_uiState.value.isRefreshing) return
        _uiState.update { it.copy(isRefreshing = true) }
        viewModelScope.launch {
            when (val result = loadPokemonPage(0)) {
                is AppResult.Success -> {
                    apply(result.value)
                    if (result.value.isOffline) {
                        _uiState.update { it.copy(message = UiMessage(R.string.ui_offline_banner)) }
                    }
                }
                is AppResult.Failure -> _uiState.update { it.copy(message = result.error.toUiMessage()) }
            }
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }

    private fun loadMore() {
        _uiState.update { it.copy(loadMore = LoadMoreState.Loading) }
        viewModelScope.launch {
            when (val result = loadPokemonPage(visibleCount.value)) {
                is AppResult.Success -> apply(result.value)
                is AppResult.Failure -> _uiState.update { it.copy(loadMore = LoadMoreState.Error(result.error)) }
            }
        }
    }

    private fun onQueryChanged(query: String) {
        if (query.isBlank()) {
            clearSearch()
        } else {
            _uiState.update { it.copy(search = it.search.copy(query = query)) }
        }
    }

    private fun submitSearch() {
        val query = _uiState.value.search.query.trim()
        if (query.isEmpty()) return
        searchJob?.cancel()
        _uiState.update { it.copy(search = it.search.copy(isActive = true, result = SearchResult.Loading)) }
        searchJob = viewModelScope.launch {
            val result = when (val outcome = searchPokemon(query)) {
                is AppResult.Success -> when (val value = outcome.value) {
                    is SearchOutcome.Found -> SearchResult.Found(value.pokemon, value.isOffline)
                    SearchOutcome.NotFound -> SearchResult.NotFound
                }
                is AppResult.Failure -> SearchResult.Error(outcome.error)
            }
            _uiState.update { it.copy(search = it.search.copy(result = result)) }
        }
    }

    private fun clearSearch() {
        searchJob?.cancel()
        _uiState.update { it.copy(search = SearchUiState()) }
    }

    private fun openDetails(pokemonId: Int) {
        val key = DetailsNavKey(pokemonId)
        // In list-detail mode a second tap swaps the detail pane instead of stacking another one.
        navigator.execute(
            if (navigator.backStack.lastOrNull() is DetailsNavKey) NavRequest.ReplaceTop(key) else NavRequest.Push(key),
        )
    }
}
