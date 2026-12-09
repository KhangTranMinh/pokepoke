package com.khangtm.pokepoke.feature.details.impl.presentation.details

import com.khangtm.pokepoke.business.domain.favourite.FakeFavourites
import com.khangtm.pokepoke.business.domain.pokemon.ObservePokemonDetailUseCase
import com.khangtm.pokepoke.business.domain.pokemon.PokemonDetail
import com.khangtm.pokepoke.business.domain.pokemon.PokemonFixtures
import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.common.DataSnapshot
import com.khangtm.pokepoke.core.navigation.FakeNavigator
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.core.testing.MainDispatcherRule
import com.khangtm.pokepoke.feature.details.api.DetailsNavKey
import com.khangtm.pokepoke.feature.home.api.HomeNavKey
import com.khangtm.pokepoke.ui.common.LoadState
import com.khangtm.pokepoke.ui.common.UiText
import com.khangtm.pokepoke.ui.translation.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class DetailsViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val detail = PokemonFixtures.pikachuDetail
    private val id = detail.summary.id

    private val detailFlow = MutableStateFlow<AppResult<DataSnapshot<PokemonDetail>>>(
        AppResult.Success(DataSnapshot(detail, isOffline = false)),
    )
    private var subscriptions = 0
    private val observeDetail = ObservePokemonDetailUseCase { requested ->
        assertEquals(id, requested)
        subscriptions++
        detailFlow
    }
    private val favourites = FakeFavourites()
    private val navigator = FakeNavigator(initialStack = listOf(HomeNavKey, DetailsNavKey(id)))

    private fun viewModel() = DetailsViewModel(
        observePokemonDetail = observeDetail,
        observeIsFavourite = favourites.observeIsFavourite,
        toggleFavourite = favourites.toggle,
        navigator = navigator,
        pokemonId = id,
    )

    private fun DetailsViewModel.message(): UiText? = uiState.value.message?.text

    @Test
    fun `the content is Loading until the detail arrives, then Content`() = runTest {
        val vm = viewModel()
        assertEquals(LoadState.Loading, vm.uiState.value.content)

        advanceUntilIdle()

        assertEquals(LoadState.Content(detail, isOffline = false), vm.uiState.value.content)
    }

    @Test
    fun `an offline snapshot is Content with isOffline`() = runTest {
        detailFlow.value = AppResult.Success(DataSnapshot(detail, isOffline = true))
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(LoadState.Content(detail, isOffline = true), vm.uiState.value.content)
    }

    @Test
    fun `a failure is Error and Retry shows Loading then the new result`() = runTest {
        detailFlow.value = AppResult.Failure(AppError.NoConnection)
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(LoadState.Error(AppError.NoConnection), vm.uiState.value.content)
        assertEquals(1, subscriptions)

        detailFlow.value = AppResult.Success(DataSnapshot(detail, isOffline = false))
        vm.onAction(DetailsUiAction.Retry)
        advanceUntilIdle()

        assertEquals(2, subscriptions)
        assertEquals(LoadState.Content(detail, isOffline = false), vm.uiState.value.content)
    }

    @Test
    fun `a later failure replaces the content with Error`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        detailFlow.value = AppResult.Failure(AppError.NotFound)
        advanceUntilIdle()

        assertEquals(LoadState.Error(AppError.NotFound), vm.uiState.value.content)
    }

    @Test
    fun `isFavourite follows the favourite state`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(false, vm.uiState.value.isFavourite)

        favourites.ids.value = listOf(id)
        advanceUntilIdle()
        assertEquals(true, vm.uiState.value.isFavourite)

        favourites.ids.value = emptyList()
        advanceUntilIdle()
        assertEquals(false, vm.uiState.value.isFavourite)
    }

    @Test
    fun `a failure reading the favourite flag is shown as not favourite without a message`() = runTest {
        favourites.ids.value = listOf(id)
        favourites.failWith = AppError.Unknown()
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(false, vm.uiState.value.isFavourite)
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun `toggling adds the favourite and says so`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(DetailsUiAction.ToggleFavourite)
        advanceUntilIdle()

        assertEquals(listOf(id), favourites.ids.value)
        assertEquals(true, vm.uiState.value.isFavourite)
        assertEquals(UiText.Res(R.string.details_added_favourite), vm.message())
    }

    @Test
    fun `toggling again removes the favourite and says so`() = runTest {
        favourites.ids.value = listOf(id)
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(DetailsUiAction.ToggleFavourite)
        advanceUntilIdle()

        assertEquals(emptyList<Int>(), favourites.ids.value)
        assertEquals(false, vm.uiState.value.isFavourite)
        assertEquals(UiText.Res(R.string.details_removed_favourite), vm.message())
    }

    @Test
    fun `a failed toggle says so and keeps the favourite as it was`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        favourites.failWith = AppError.Unknown()

        vm.onAction(DetailsUiAction.ToggleFavourite)
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.ui_error_unknown_message), vm.message())
        assertEquals(emptyList<Int>(), favourites.ids.value)
    }

    @Test
    fun `a toggle refused with 409 favourite_limit_reached shows the limit text`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        favourites.failWith = AppError.Server(409, "favourite_limit_reached")

        vm.onAction(DetailsUiAction.ToggleFavourite)
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.error_favourite_limit_reached_message), vm.message())
        assertEquals(emptyList<Int>(), favourites.ids.value)
    }

    @Test
    fun `a toggle while offline shows the no connection text`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        favourites.failWith = AppError.NoConnection

        vm.onAction(DetailsUiAction.ToggleFavourite)
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.ui_error_no_connection_message), vm.message())
    }

    @Test
    fun `MessageShown clears the message`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(DetailsUiAction.ToggleFavourite)
        advanceUntilIdle()

        vm.onAction(DetailsUiAction.MessageShown)

        assertNull(vm.uiState.value.message)
    }

    @Test
    fun `the message survives a change of content`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(DetailsUiAction.ToggleFavourite)
        advanceUntilIdle()

        detailFlow.value = AppResult.Failure(AppError.NoConnection)
        advanceUntilIdle()
        vm.onAction(DetailsUiAction.Retry)
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.details_added_favourite), vm.message())
    }

    @Test
    fun `Back goes back`() = runTest {
        val vm = viewModel()

        vm.onAction(DetailsUiAction.Back)

        assertEquals(1, navigator.backCount)
    }

    @Test
    fun `OpenEvolution with another id pushes its details`() = runTest {
        val vm = viewModel()

        vm.onAction(DetailsUiAction.OpenEvolution(26))

        assertEquals(listOf<NavRequest>(NavRequest.Push(DetailsNavKey(26))), navigator.requests)
    }

    @Test
    fun `OpenEvolution with the id on screen does nothing`() = runTest {
        val vm = viewModel()

        vm.onAction(DetailsUiAction.OpenEvolution(id))

        assertEquals(emptyList<NavRequest>(), navigator.requests)
    }
}
