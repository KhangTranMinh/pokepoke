package com.khangtm.pokepoke.feature.favourite.impl.presentation.favourite

import com.khangtm.pokepoke.business.domain.favourite.FakeFavourites
import com.khangtm.pokepoke.business.domain.favourite.FavouritePokemon
import com.khangtm.pokepoke.business.domain.favourite.RefreshFavouritesUseCase
import com.khangtm.pokepoke.business.domain.favourite.RemoveFavouriteUseCase
import com.khangtm.pokepoke.business.domain.pokemon.PokemonFixtures
import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.navigation.FakeNavigator
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.core.testing.MainDispatcherRule
import com.khangtm.pokepoke.feature.auth.api.LoginNavKey
import com.khangtm.pokepoke.feature.details.api.DetailsNavKey
import com.khangtm.pokepoke.feature.favourite.api.FavouriteNavKey
import com.khangtm.pokepoke.feature.favourite.impl.domain.FavouriteState
import com.khangtm.pokepoke.feature.favourite.impl.domain.ObserveFavouriteStateUseCase
import com.khangtm.pokepoke.ui.common.UiText
import com.khangtm.pokepoke.ui.translation.R
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class FavouriteViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val pikachu = PokemonFixtures.pikachu
    private val bulbasaur = PokemonFixtures.bulbasaur
    private val state = MutableStateFlow<AppResult<FavouriteState>>(AppResult.Success(FavouriteState.LoggedOut))
    private var subscriptions = 0
    private val observe = ObserveFavouriteStateUseCase {
        subscriptions++
        state
    }
    private var refreshCalls = 0
    private var refreshGate: CompletableDeferred<Unit>? = null
    private var refreshResult: AppResult<Unit> = AppResult.Success(Unit)
    private val refresh = RefreshFavouritesUseCase {
        refreshCalls++
        refreshGate?.await()
        refreshResult
    }
    private var removeResult: AppResult<Unit> = AppResult.Success(Unit)
    private val removed = mutableListOf<Int>()
    private val remove = RemoveFavouriteUseCase { id ->
        removed += id
        removeResult
    }
    private val navigator = FakeNavigator(initialStack = listOf(FavouriteNavKey))

    private fun viewModel() = FavouriteViewModel(observe, refresh, remove, navigator)

    private fun items(vararg pokemon: com.khangtm.pokepoke.business.domain.pokemon.PokemonSummary) =
        AppResult.Success(FavouriteState.Items(pokemon.mapIndexed { i, p -> FavouritePokemon(p, (10 - i).toLong()) }))

    private fun FavouriteViewModel.content() = uiState.value.content
    private fun FavouriteViewModel.message() = uiState.value.message?.text

    @Test
    fun `logged out shows LoggedOut`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(FavouriteUiState(FavouriteContent.LoggedOut), vm.uiState.value)
    }

    @Test
    fun `signed in without favourites shows Empty`() = runTest {
        state.value = items()
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(FavouriteUiState(FavouriteContent.Empty), vm.uiState.value)
    }

    @Test
    fun `signed in with favourites shows the Pokemon in order`() = runTest {
        state.value = items(pikachu, bulbasaur)
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(FavouriteUiState(FavouriteContent.Items(listOf(pikachu, bulbasaur))), vm.uiState.value)
    }

    @Test
    fun `login and logout move between the states`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        state.value = items(pikachu)
        advanceUntilIdle()
        assertEquals(FavouriteUiState(FavouriteContent.Items(listOf(pikachu))), vm.uiState.value)

        state.value = AppResult.Success(FavouriteState.LoggedOut)
        advanceUntilIdle()
        assertEquals(FavouriteUiState(FavouriteContent.LoggedOut), vm.uiState.value)
    }

    @Test
    fun `a failure shows Error and Retry subscribes again`() = runTest {
        state.value = AppResult.Failure(AppError.Unknown())
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(FavouriteUiState(FavouriteContent.Error(AppError.Unknown())), vm.uiState.value)
        assertEquals(1, subscriptions)

        state.value = items(pikachu)
        vm.onAction(FavouriteUiAction.Retry)
        advanceUntilIdle()

        assertEquals(2, subscriptions)
        assertEquals(FavouriteUiState(FavouriteContent.Items(listOf(pikachu))), vm.uiState.value)
    }

    @Test
    fun `Retry shows Loading while the new subscription has not emitted`() = runTest {
        state.value = AppResult.Failure(AppError.Unknown())
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(FavouriteUiAction.Retry)

        assertEquals(FavouriteUiState(FavouriteContent.Loading, isRefreshing = true), vm.uiState.value)
    }

    @Test
    fun `Login pushes the login screen with no pending request`() = runTest {
        val vm = viewModel()

        vm.onAction(FavouriteUiAction.Login)

        assertEquals(listOf<NavRequest>(NavRequest.Push(LoginNavKey(pending = null))), navigator.requests)
    }

    @Test
    fun `OpenDetails pushes the details`() = runTest {
        val vm = viewModel()

        vm.onAction(FavouriteUiAction.OpenDetails(25))

        assertEquals(listOf<NavRequest>(NavRequest.Push(DetailsNavKey(25))), navigator.requests)
    }

    @Test
    fun `OpenDetails replaces the details already on top`() = runTest {
        val nav = FakeNavigator(initialStack = listOf(FavouriteNavKey, DetailsNavKey(1)))
        val vm = FavouriteViewModel(observe, refresh, remove, nav)

        vm.onAction(FavouriteUiAction.OpenDetails(25))

        assertEquals(listOf<NavRequest>(NavRequest.ReplaceTop(DetailsNavKey(25))), nav.requests)
    }

    @Test
    fun `Remove success shows the removed message with the name`() = runTest {
        state.value = items(pikachu, bulbasaur)
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(FavouriteUiAction.Remove(25))
        advanceUntilIdle()

        assertEquals(listOf(25), removed)
        assertEquals(UiText.Res(R.string.favourite_removed, listOf("Pikachu")), vm.message())
    }

    @Test
    fun `the message survives a new emission of the list`() = runTest {
        state.value = items(pikachu, bulbasaur)
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(FavouriteUiAction.Remove(25))
        advanceUntilIdle()

        state.value = items(bulbasaur)
        advanceUntilIdle()

        assertEquals(FavouriteContent.Items(listOf(bulbasaur)), vm.content())
        assertEquals(UiText.Res(R.string.favourite_removed, listOf("Pikachu")), vm.message())
    }

    @Test
    fun `Remove failure shows the error message`() = runTest {
        state.value = items(pikachu)
        removeResult = AppResult.Failure(AppError.Unknown())
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(FavouriteUiAction.Remove(25))
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.ui_error_unknown_message), vm.message())
    }

    @Test
    fun `MessageShown clears the message`() = runTest {
        state.value = items(pikachu, bulbasaur)
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(FavouriteUiAction.Remove(25))
        advanceUntilIdle()

        vm.onAction(FavouriteUiAction.MessageShown)

        assertNull(vm.uiState.value.message)
    }

    @Test
    fun `MessageShown outside Items changes nothing`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(FavouriteUiAction.MessageShown)

        assertEquals(FavouriteContent.LoggedOut, vm.content())
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun `Remove failure keeps the content`() = runTest {
        state.value = items(pikachu)
        removeResult = AppResult.Failure(AppError.Unknown())
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(FavouriteUiAction.Remove(25))
        advanceUntilIdle()

        assertEquals(FavouriteContent.Items(listOf(pikachu)), vm.content())
    }

    @Test
    fun `changing the content does not clear the message`() = runTest {
        state.value = items(pikachu)
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(FavouriteUiAction.Remove(25))
        advanceUntilIdle()
        val expected = UiText.Res(R.string.favourite_removed, listOf("Pikachu"))

        state.value = AppResult.Success(FavouriteState.LoggedOut)
        advanceUntilIdle()
        assertEquals(FavouriteContent.LoggedOut, vm.content())
        assertEquals(expected, vm.message())

        state.value = AppResult.Failure(AppError.Unknown())
        advanceUntilIdle()
        assertEquals(FavouriteContent.Error(AppError.Unknown()), vm.content())
        assertEquals(expected, vm.message())
    }

    @Test
    fun `removing the last favourite ends in Empty with the message (list updates first)`() = runTest {
        state.value = items(pikachu)
        val vm = FavouriteViewModel(
            observe,
            refresh,
            { id ->
                state.value = items()
                AppResult.Success(Unit)
            },
            navigator,
        )
        advanceUntilIdle()

        vm.onAction(FavouriteUiAction.Remove(25))
        advanceUntilIdle()

        assertEquals(FavouriteContent.Empty, vm.content())
        assertEquals(UiText.Res(R.string.favourite_removed, listOf("Pikachu")), vm.message())
    }

    @Test
    fun `removing the last favourite ends in Empty with the message (list updates after)`() = runTest {
        state.value = items(pikachu)
        val gate = CompletableDeferred<Unit>()
        val vm = FavouriteViewModel(
            observe,
            refresh,
            { id ->
                gate.await()
                AppResult.Success(Unit)
            },
            navigator,
        )
        advanceUntilIdle()

        vm.onAction(FavouriteUiAction.Remove(25))
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()
        state.value = items()
        advanceUntilIdle()

        assertEquals(FavouriteContent.Empty, vm.content())
        assertEquals(UiText.Res(R.string.favourite_removed, listOf("Pikachu")), vm.message())
    }

    @Test
    fun `removing the last favourite with the real fake ends in Empty with the message`() = runTest {
        val favourites = FakeFavourites().apply {
            summaries[25] = pikachu
            ids.value = listOf(25)
        }
        val observeReal = ObserveFavouriteStateUseCase {
            favourites.observeFavouritePokemon().map { r ->
                when (r) {
                    is AppResult.Success -> AppResult.Success(FavouriteState.Items(r.value))
                    is AppResult.Failure -> AppResult.Failure(r.error)
                }
            }
        }
        val vm = FavouriteViewModel(observeReal, favourites.refresh, favourites.remove, navigator)
        advanceUntilIdle()
        assertEquals(FavouriteUiState(FavouriteContent.Items(listOf(pikachu))), vm.uiState.value)

        vm.onAction(FavouriteUiAction.Remove(25))
        advanceUntilIdle()

        assertEquals(FavouriteContent.Empty, vm.content())
        assertEquals(UiText.Res(R.string.favourite_removed, listOf("Pikachu")), vm.message())
    }

    // --- Sync with the server (T25d) -----------------------------------------------------------------------

    @Test
    fun `entering the tab signed in refreshes once`() = runTest {
        state.value = items(pikachu)
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(1, refreshCalls)
        assertEquals(FavouriteUiState(FavouriteContent.Items(listOf(pikachu))), vm.uiState.value)
    }

    @Test
    fun `signed out does not refresh`() = runTest {
        viewModel()
        advanceUntilIdle()

        assertEquals(0, refreshCalls)
    }

    @Test
    fun `list changes while signed in do not refresh again`() = runTest {
        state.value = items(pikachu)
        viewModel()
        advanceUntilIdle()

        state.value = items(pikachu, bulbasaur)
        advanceUntilIdle()
        state.value = items()
        advanceUntilIdle()

        assertEquals(1, refreshCalls)
    }

    @Test
    fun `every switch to signed in refreshes`() = runTest {
        viewModel()
        advanceUntilIdle()
        state.value = items(pikachu)
        advanceUntilIdle()
        assertEquals(1, refreshCalls)

        state.value = AppResult.Success(FavouriteState.LoggedOut)
        advanceUntilIdle()
        state.value = items(pikachu)
        advanceUntilIdle()

        assertEquals(2, refreshCalls)
    }

    @Test
    fun `while refreshing the cached list stays and isRefreshing is true`() = runTest {
        state.value = items(pikachu)
        refreshGate = CompletableDeferred()
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(FavouriteUiState(FavouriteContent.Items(listOf(pikachu)), isRefreshing = true), vm.uiState.value)

        refreshGate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(FavouriteUiState(FavouriteContent.Items(listOf(pikachu))), vm.uiState.value)
    }

    @Test
    fun `an empty cache is Loading while the first refresh runs, then Empty`() = runTest {
        state.value = items()
        refreshGate = CompletableDeferred()
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(FavouriteUiState(FavouriteContent.Loading, isRefreshing = true), vm.uiState.value)

        refreshGate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(FavouriteUiState(FavouriteContent.Empty), vm.uiState.value)
    }

    @Test
    fun `Refresh (pull) fetches again, and a second pull while refreshing is ignored`() = runTest {
        state.value = items(pikachu)
        val vm = viewModel()
        advanceUntilIdle()

        refreshGate = CompletableDeferred()
        vm.onAction(FavouriteUiAction.Refresh)
        vm.onAction(FavouriteUiAction.Refresh)
        advanceUntilIdle()
        assertEquals(2, refreshCalls)
        assertEquals(true, vm.uiState.value.isRefreshing)

        refreshGate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(false, vm.uiState.value.isRefreshing)
    }

    @Test
    fun `refresh without network and with a cache keeps the list and shows the offline flag`() = runTest {
        state.value = items(pikachu)
        refreshResult = AppResult.Failure(AppError.NoConnection)
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(FavouriteUiState(FavouriteContent.Items(listOf(pikachu)), isOffline = true), vm.uiState.value)

        refreshResult = AppResult.Success(Unit)
        vm.onAction(FavouriteUiAction.Refresh)
        advanceUntilIdle()
        assertEquals(FavouriteUiState(FavouriteContent.Items(listOf(pikachu))), vm.uiState.value)
    }

    @Test
    fun `another refresh error with a cache keeps the list and shows the sync snackbar`() = runTest {
        state.value = items(pikachu)
        refreshResult = AppResult.Failure(AppError.Server(503, "not_ready"))
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(FavouriteContent.Items(listOf(pikachu)), vm.content())
        assertEquals(false, vm.uiState.value.isOffline)
        assertEquals(UiText.Res(R.string.favourite_sync_error), vm.message())
    }

    @Test
    fun `refresh error without a cache shows Error, and Retry refreshes again`() = runTest {
        state.value = items()
        refreshResult = AppResult.Failure(AppError.NoConnection)
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(FavouriteUiState(FavouriteContent.Error(AppError.NoConnection)), vm.uiState.value)

        refreshResult = AppResult.Success(Unit)
        vm.onAction(FavouriteUiAction.Retry)
        advanceUntilIdle()

        assertEquals(2, refreshCalls)
        assertEquals(FavouriteUiState(FavouriteContent.Empty), vm.uiState.value)
    }

    @Test
    fun `Retry after a refresh error shows Loading while it runs`() = runTest {
        state.value = items()
        refreshResult = AppResult.Failure(AppError.NoConnection)
        val vm = viewModel()
        advanceUntilIdle()

        refreshGate = CompletableDeferred()
        vm.onAction(FavouriteUiAction.Retry)
        advanceUntilIdle()

        assertEquals(FavouriteUiState(FavouriteContent.Loading, isRefreshing = true), vm.uiState.value)
    }

    @Test
    fun `the Error from a failed refresh stays after the cache emits again`() = runTest {
        state.value = items()
        refreshResult = AppResult.Failure(AppError.NoConnection)
        val vm = viewModel()
        advanceUntilIdle()

        state.value = items()
        advanceUntilIdle()

        assertEquals(FavouriteContent.Error(AppError.NoConnection), vm.content())
    }

    @Test
    fun `removing the last favourite after a failed refresh ends in Empty, not Error`() = runTest {
        state.value = items(pikachu)
        refreshResult = AppResult.Failure(AppError.NoConnection)
        val vm = viewModel()
        advanceUntilIdle()

        state.value = items()
        advanceUntilIdle()

        assertEquals(FavouriteContent.Empty, vm.content())
        assertEquals(false, vm.uiState.value.isOffline)
    }

    @Test
    fun `Remove refused by the server shows its error text`() = runTest {
        state.value = items(pikachu)
        removeResult = AppResult.Failure(AppError.NoConnection)
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(FavouriteUiAction.Remove(25))
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.ui_error_no_connection_message), vm.message())
        assertEquals(FavouriteContent.Items(listOf(pikachu)), vm.content())
    }
}
