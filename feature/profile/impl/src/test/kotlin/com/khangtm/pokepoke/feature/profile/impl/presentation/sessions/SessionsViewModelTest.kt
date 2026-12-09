package com.khangtm.pokepoke.feature.profile.impl.presentation.sessions

import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.navigation.FakeNavigator
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.core.testing.MainDispatcherRule
import com.khangtm.pokepoke.feature.auth.api.AuthState
import com.khangtm.pokepoke.feature.auth.api.DeviceSession
import com.khangtm.pokepoke.feature.auth.api.FakeAuthSession
import com.khangtm.pokepoke.feature.auth.api.GetSessionsUseCase
import com.khangtm.pokepoke.feature.auth.api.RevokeSessionUseCase
import com.khangtm.pokepoke.feature.auth.api.Session
import com.khangtm.pokepoke.feature.profile.api.ProfileNavKey
import com.khangtm.pokepoke.feature.profile.api.SessionsNavKey
import com.khangtm.pokepoke.ui.common.UiText
import com.khangtm.pokepoke.ui.translation.R
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SessionsViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val auth = FakeAuthSession().apply {
        state.value = AppResult.Success(AuthState.LoggedIn(Session("u1", "ash@example.com", "Ash", 1L)))
    }
    private val navigator = FakeNavigator(initialStack = listOf(ProfileNavKey, SessionsNavKey))
    private val here = SessionsSamples.thisDevice
    private val other = SessionsSamples.otherDevice

    /** What `GetSessionsUseCase` answers, one entry per call (the last one repeats). */
    private var loads: MutableList<AppResult<List<DeviceSession>>> = mutableListOf(AppResult.Success(listOf(here, other)))
    private var loadCount = 0
    private var revokeResult: AppResult<Unit> = AppResult.Success(Unit)
    private val revoked = mutableListOf<String>()

    private fun viewModel() = SessionsViewModel(
        getSessions = GetSessionsUseCase { loads[minOf(loadCount++, loads.lastIndex)] },
        revokeSession = RevokeSessionUseCase {
            revoked += it
            revokeResult
        },
        observeAuthState = auth.observeAuthState,
        navigator = navigator,
    )

    @Test
    fun `starts loading, then shows the sessions`() = runTest {
        val vm = viewModel()
        assertEquals(SessionsContent.Loading, vm.uiState.value.content)

        advanceUntilIdle()

        assertEquals(SessionsContent.Items(listOf(here, other)), vm.uiState.value.content)
    }

    @Test
    fun `an empty list is Empty`() = runTest {
        loads = mutableListOf(AppResult.Success(emptyList()))
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(SessionsContent.Empty, vm.uiState.value.content)
    }

    @Test
    fun `a failure shows Error and Retry loads again`() = runTest {
        loads = mutableListOf(AppResult.Failure(AppError.NoConnection), AppResult.Success(listOf(here)))
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(SessionsContent.Error(AppError.NoConnection), vm.uiState.value.content)

        vm.onAction(SessionsUiAction.Retry)
        assertEquals(SessionsContent.Loading, vm.uiState.value.content)
        advanceUntilIdle()

        assertEquals(SessionsContent.Items(listOf(here)), vm.uiState.value.content)
    }

    @Test
    fun `Revoke asks for confirmation and DismissRevoke cancels without calling the server`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(SessionsUiAction.Revoke(other))
        assertEquals(other, vm.uiState.value.confirmRevoke)
        vm.onAction(SessionsUiAction.DismissRevoke)
        advanceUntilIdle()

        assertNull(vm.uiState.value.confirmRevoke)
        assertTrue(revoked.isEmpty())
    }

    @Test
    fun `this device cannot be revoked from the list`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(SessionsUiAction.Revoke(here))

        assertNull(vm.uiState.value.confirmRevoke)
    }

    @Test
    fun `ConfirmRevoke deletes the session and shows the reloaded list`() = runTest {
        loads = mutableListOf(AppResult.Success(listOf(here, other)), AppResult.Success(listOf(here)))
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(SessionsUiAction.Revoke(other))

        vm.onAction(SessionsUiAction.ConfirmRevoke)
        advanceUntilIdle()

        assertEquals(listOf("s2"), revoked)
        assertEquals(2, loadCount)
        assertEquals(SessionsContent.Items(listOf(here)), vm.uiState.value.content)
        assertNull(vm.uiState.value.confirmRevoke)
        assertNull(vm.uiState.value.revokingId)
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun `when the reload fails the revoked session is still gone from the list`() = runTest {
        loads = mutableListOf(AppResult.Success(listOf(here, other)), AppResult.Failure(AppError.NoConnection))
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(SessionsUiAction.Revoke(other))

        vm.onAction(SessionsUiAction.ConfirmRevoke)
        advanceUntilIdle()

        assertEquals(SessionsContent.Items(listOf(here)), vm.uiState.value.content)
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun `a failed revoke keeps the list and shows the error as a message`() = runTest {
        revokeResult = AppResult.Failure(AppError.NoConnection)
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(SessionsUiAction.Revoke(other))

        vm.onAction(SessionsUiAction.ConfirmRevoke)
        advanceUntilIdle()

        assertEquals(SessionsContent.Items(listOf(here, other)), vm.uiState.value.content)
        assertEquals(1, loadCount)
        assertNull(vm.uiState.value.revokingId)
        assertTrue(vm.uiState.value.message?.text is UiText.Res)
        vm.onAction(SessionsUiAction.MessageShown)
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun `Back goes back`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(SessionsUiAction.Back)

        assertEquals(listOf<androidx.navigation3.runtime.NavKey>(ProfileNavKey), navigator.backStack)
    }

    @Test
    fun `being signed out (a 401) resets to the Me tab`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        assertTrue(navigator.requests.isEmpty())

        auth.state.value = AppResult.Success(AuthState.LoggedOut)
        advanceUntilIdle()

        assertEquals(listOf<NavRequest>(NavRequest.ResetTo(listOf(ProfileNavKey))), navigator.requests)
        assertEquals(SessionsContent.Items(listOf(here, other)), vm.uiState.value.content)
    }
}
