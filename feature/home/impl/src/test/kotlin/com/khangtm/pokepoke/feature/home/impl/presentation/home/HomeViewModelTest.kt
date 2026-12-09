package com.khangtm.pokepoke.feature.home.impl.presentation.home

import com.khangtm.pokepoke.business.domain.pokemon.LoadPokemonPageUseCase
import com.khangtm.pokepoke.business.domain.pokemon.ObservePokemonListUseCase
import com.khangtm.pokepoke.business.domain.pokemon.PageResult
import com.khangtm.pokepoke.business.domain.pokemon.PokemonFixtures
import com.khangtm.pokepoke.business.domain.pokemon.SearchOutcome
import com.khangtm.pokepoke.business.domain.pokemon.SearchPokemonUseCase
import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.navigation.FakeNavigator
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.core.navigation.TestNavKey
import com.khangtm.pokepoke.core.testing.MainDispatcherRule
import com.khangtm.pokepoke.feature.details.api.DetailsNavKey
import com.khangtm.pokepoke.feature.home.api.HomeNavKey
import com.khangtm.pokepoke.ui.common.LoadMoreState
import com.khangtm.pokepoke.ui.common.UiText
import com.khangtm.pokepoke.ui.translation.R
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val list = MutableStateFlow<AppResult<List<com.khangtm.pokepoke.business.domain.pokemon.PokemonSummary>>>(
        AppResult.Success(emptyList()),
    )
    private val observedLimits = mutableListOf<Int>()
    private val observe = ObservePokemonListUseCase { limit ->
        observedLimits += limit
        list
    }

    private val loadedOffsets = mutableListOf<Int>()
    private var loadResult: AppResult<PageResult> = AppResult.Success(PageResult(20, isOffline = false, endReached = false))
    private var loadGate: CompletableDeferred<Unit>? = null
    private val load = LoadPokemonPageUseCase { offset ->
        loadedOffsets += offset
        loadGate?.await()
        loadResult
    }

    private val searchedQueries = mutableListOf<String>()
    private var searchResult: AppResult<SearchOutcome> = AppResult.Success(SearchOutcome.NotFound)
    private val search = SearchPokemonUseCase { query ->
        searchedQueries += query
        searchResult
    }

    private val navigator = FakeNavigator(listOf(HomeNavKey))

    private fun TestScope.viewModel(): HomeViewModel =
        HomeViewModel(observe, load, search, navigator).also { advanceUntilIdle() }

    private fun page(visible: Int, offline: Boolean = false, end: Boolean = false) =
        AppResult.Success(PageResult(visible, offline, end))

    private fun message(vm: HomeViewModel) = (vm.uiState.value.message?.text as? UiText.Res)?.id

    @Test
    fun `init online loads the first page then shows the list`() = runTest(mainDispatcher.testDispatcher) {
        list.value = AppResult.Success(listOf(PokemonFixtures.bulbasaur))
        val vm = viewModel()

        val state = vm.uiState.value
        assertEquals(listOf(0), loadedOffsets)
        assertEquals(InitialLoad.Done, state.initialLoad)
        assertEquals(listOf(PokemonFixtures.bulbasaur), state.items)
        assertEquals(false, state.isOffline)
        assertEquals(LoadMoreState.Idle, state.loadMore)
        assertEquals(20, observedLimits.last())
    }

    @Test
    fun `init is loading until the first page arrives`() = runTest(mainDispatcher.testDispatcher) {
        loadGate = CompletableDeferred()
        val vm = viewModel()
        assertEquals(InitialLoad.Loading, vm.uiState.value.initialLoad)

        loadGate?.complete(Unit)
        advanceUntilIdle()

        assertEquals(InitialLoad.Done, vm.uiState.value.initialLoad)
    }

    @Test
    fun `init offline with a cache shows the list and the offline flag`() = runTest(mainDispatcher.testDispatcher) {
        loadResult = page(20, offline = true)
        val vm = viewModel()

        assertEquals(InitialLoad.Done, vm.uiState.value.initialLoad)
        assertTrue(vm.uiState.value.isOffline)
    }

    @Test
    fun `init failure shows the error and retry loads again`() = runTest(mainDispatcher.testDispatcher) {
        loadResult = AppResult.Failure(AppError.NoConnection)
        val vm = viewModel()
        assertEquals(InitialLoad.Error(AppError.NoConnection), vm.uiState.value.initialLoad)

        loadResult = page(20)
        vm.onAction(HomeUiAction.Retry)
        assertEquals(InitialLoad.Loading, vm.uiState.value.initialLoad)
        advanceUntilIdle()

        assertEquals(listOf(0, 0), loadedOffsets)
        assertEquals(InitialLoad.Done, vm.uiState.value.initialLoad)
    }

    @Test
    fun `end reached on the first page is shown in the footer state`() = runTest(mainDispatcher.testDispatcher) {
        loadResult = page(20, end = true)
        val vm = viewModel()

        assertEquals(LoadMoreState.EndReached, vm.uiState.value.loadMore)
    }

    @Test
    fun `a failure of the list stream becomes a message`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()

        list.value = AppResult.Failure(AppError.Unknown())
        advanceUntilIdle()

        assertEquals(R.string.ui_error_unknown_message, message(vm))
        vm.onAction(HomeUiAction.MessageShown)
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun `reach end loads the next page and raises the visible count`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()

        loadResult = page(40)
        vm.onAction(HomeUiAction.ReachEnd)
        assertEquals(LoadMoreState.Loading, vm.uiState.value.loadMore)
        advanceUntilIdle()

        assertEquals(listOf(0, 20), loadedOffsets)
        assertEquals(LoadMoreState.Idle, vm.uiState.value.loadMore)
        assertEquals(40, observedLimits.last())
    }

    @Test
    fun `reach end that reaches the last page ends the list`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()

        loadResult = page(40, end = true)
        vm.onAction(HomeUiAction.ReachEnd)
        advanceUntilIdle()

        assertEquals(LoadMoreState.EndReached, vm.uiState.value.loadMore)
        vm.onAction(HomeUiAction.ReachEnd)
        advanceUntilIdle()
        assertEquals(listOf(0, 20), loadedOffsets)
    }

    @Test
    fun `load more failure shows the footer error and retry loads again`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()

        loadResult = AppResult.Failure(AppError.NoConnection)
        vm.onAction(HomeUiAction.ReachEnd)
        advanceUntilIdle()
        assertEquals(LoadMoreState.Error(AppError.NoConnection), vm.uiState.value.loadMore)

        loadResult = page(40)
        vm.onAction(HomeUiAction.RetryLoadMore)
        advanceUntilIdle()

        assertEquals(listOf(0, 20, 20), loadedOffsets)
        assertEquals(LoadMoreState.Idle, vm.uiState.value.loadMore)
    }

    @Test
    fun `reach end is ignored while a page is loading`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()
        loadGate = CompletableDeferred()

        vm.onAction(HomeUiAction.ReachEnd)
        vm.onAction(HomeUiAction.ReachEnd)
        advanceUntilIdle()

        assertEquals(listOf(0, 20), loadedOffsets)
        loadGate?.complete(Unit)
        advanceUntilIdle()
    }

    @Test
    fun `reach end is ignored before the initial load is done`() = runTest(mainDispatcher.testDispatcher) {
        loadResult = AppResult.Failure(AppError.NoConnection)
        val vm = viewModel()

        vm.onAction(HomeUiAction.ReachEnd)
        advanceUntilIdle()

        assertEquals(listOf(0), loadedOffsets)
    }

    @Test
    fun `refresh reloads from the start and clears the refreshing flag`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()
        loadGate = CompletableDeferred()

        vm.onAction(HomeUiAction.Refresh)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isRefreshing)
        loadGate?.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf(0, 0), loadedOffsets)
        assertEquals(false, vm.uiState.value.isRefreshing)
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun `refresh offline shows the offline message`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()

        loadResult = page(20, offline = true)
        vm.onAction(HomeUiAction.Refresh)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isOffline)
        assertEquals(R.string.ui_offline_banner, message(vm))
        assertEquals(false, vm.uiState.value.isRefreshing)
    }

    @Test
    fun `refresh failure shows the error message`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()

        loadResult = AppResult.Failure(AppError.Server(500))
        vm.onAction(HomeUiAction.Refresh)
        advanceUntilIdle()

        assertNotNull(vm.uiState.value.message)
        assertEquals(InitialLoad.Done, vm.uiState.value.initialLoad)
        assertEquals(false, vm.uiState.value.isRefreshing)
    }

    @Test
    fun `search found shows every result in order`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()
        val items = listOf(PokemonFixtures.pikachu, PokemonFixtures.raichu, PokemonFixtures.pichu)
        searchResult = AppResult.Success(SearchOutcome.Found(items, isOffline = true))

        vm.onAction(HomeUiAction.QueryChanged("  Pikachu "))
        vm.onAction(HomeUiAction.SubmitSearch)
        assertEquals(SearchResult.Loading, vm.uiState.value.search.result)
        assertTrue(vm.uiState.value.search.isActive)
        advanceUntilIdle()

        assertEquals(listOf("Pikachu"), searchedQueries)
        assertEquals(SearchResult.Found(items, isOffline = true), vm.uiState.value.search.result)
        assertTrue(vm.uiState.value.search.isOfflineResult)
    }

    @Test
    fun `an online search result is not an offline result`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()
        searchResult = AppResult.Success(SearchOutcome.Found(listOf(PokemonFixtures.pikachu), isOffline = false))

        vm.onAction(HomeUiAction.QueryChanged("pikachu"))
        vm.onAction(HomeUiAction.SubmitSearch)
        advanceUntilIdle()

        assertEquals(false, vm.uiState.value.search.isOfflineResult)
    }

    @Test
    fun `search not found`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()

        vm.onAction(HomeUiAction.QueryChanged("zzz"))
        vm.onAction(HomeUiAction.SubmitSearch)
        advanceUntilIdle()

        assertEquals(SearchResult.NotFound, vm.uiState.value.search.result)
    }

    @Test
    fun `search failure shows the error`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()
        searchResult = AppResult.Failure(AppError.NoConnection)

        vm.onAction(HomeUiAction.QueryChanged("pikachu"))
        vm.onAction(HomeUiAction.SubmitSearch)
        advanceUntilIdle()

        assertEquals(SearchResult.Error(AppError.NoConnection), vm.uiState.value.search.result)
    }

    @Test
    fun `submitting a blank query does nothing`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()

        vm.onAction(HomeUiAction.SubmitSearch)
        advanceUntilIdle()

        assertTrue(searchedQueries.isEmpty())
        assertEquals(SearchUiState(), vm.uiState.value.search)
    }

    @Test
    fun `clearing the query or the search returns to the list`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()
        vm.onAction(HomeUiAction.QueryChanged("pikachu"))
        vm.onAction(HomeUiAction.SubmitSearch)
        advanceUntilIdle()

        vm.onAction(HomeUiAction.ClearSearch)
        assertEquals(SearchUiState(), vm.uiState.value.search)

        vm.onAction(HomeUiAction.QueryChanged("pikachu"))
        vm.onAction(HomeUiAction.SubmitSearch)
        advanceUntilIdle()
        vm.onAction(HomeUiAction.QueryChanged("   "))
        assertEquals(SearchUiState(), vm.uiState.value.search)
    }

    @Test
    fun `clearing while a search is running drops its result`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()
        vm.onAction(HomeUiAction.QueryChanged("pikachu"))
        vm.onAction(HomeUiAction.SubmitSearch)

        vm.onAction(HomeUiAction.ClearSearch)
        advanceUntilIdle()

        assertEquals(SearchUiState(), vm.uiState.value.search)
    }

    @Test
    fun `open details pushes from the list`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()

        vm.onAction(HomeUiAction.OpenDetails(25))

        assertEquals(listOf<NavRequest>(NavRequest.Push(DetailsNavKey(25))), navigator.requests)
    }

    @Test
    fun `open details replaces the top when details is already open`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()
        navigator.execute(NavRequest.Push(DetailsNavKey(1)))

        vm.onAction(HomeUiAction.OpenDetails(25))

        assertEquals(NavRequest.ReplaceTop(DetailsNavKey(25)), navigator.requests.last())
        assertEquals(listOf(HomeNavKey, DetailsNavKey(25)), navigator.backStack.toList())
    }

    @Test
    fun `open details pushes when the top is another screen`() = runTest(mainDispatcher.testDispatcher) {
        val nav = FakeNavigator(listOf(TestNavKey(1)))
        val vm = HomeViewModel(observe, load, search, nav)
        advanceUntilIdle()

        vm.onAction(HomeUiAction.OpenDetails(7))

        assertEquals(listOf<NavRequest>(NavRequest.Push(DetailsNavKey(7))), nav.requests)
    }
}
