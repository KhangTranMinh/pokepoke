package com.khangtm.pokepoke.feature.auth.impl.presentation.login

import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.navigation.FakeNavigator
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.core.navigation.TestNavKey
import com.khangtm.pokepoke.core.testing.MainDispatcherRule
import com.khangtm.pokepoke.feature.auth.api.LoginNavKey
import com.khangtm.pokepoke.feature.auth.api.Session
import com.khangtm.pokepoke.feature.auth.impl.domain.LoginOutcome
import com.khangtm.pokepoke.feature.auth.impl.domain.LoginUseCase
import com.khangtm.pokepoke.ui.common.UiText
import com.khangtm.pokepoke.ui.translation.R
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val pending = NavRequest.Push(TestNavKey(25))
    private val navigator = FakeNavigator(initialStack = listOf(TestNavKey(1), LoginNavKey(pending)))
    private val calls = mutableListOf<String>()
    private var result: AppResult<LoginOutcome> =
        AppResult.Success(LoginOutcome.LoggedIn(Session("u1", "ash@example.com", "Ash", 1L)))
    private val login = LoginUseCase { idToken ->
        calls += idToken
        result
    }

    private fun viewModel(pending: NavRequest? = this.pending) = LoginViewModel(login, navigator, pending)

    @Test
    fun `starts idle without a message`() {
        assertEquals(LoginUiState(), viewModel().uiState.value)
    }

    @Test
    fun `tapping Google shows the loading state without signing in yet`() {
        val viewModel = viewModel()

        viewModel.onAction(LoginUiAction.GoogleClicked)

        assertTrue(viewModel.uiState.value.isSubmitting)
        assertTrue(calls.isEmpty())
    }

    @Test
    fun `a received token signs in, goes back, then runs the pending request`() = runTest(mainDispatcher.testDispatcher) {
        val viewModel = viewModel()
        viewModel.onAction(LoginUiAction.GoogleClicked)

        viewModel.onAction(LoginUiAction.GoogleTokenReceived("g-token"))
        assertTrue(viewModel.uiState.value.isSubmitting)
        advanceUntilIdle()

        assertEquals(listOf("g-token"), calls)
        assertEquals(1, navigator.backCount)
        assertEquals(listOf<NavRequest>(pending), navigator.requests)
        assertEquals(listOf(TestNavKey(1), TestNavKey(25)), navigator.backStack.toList())
    }

    @Test
    fun `logged in without a pending request only goes back`() = runTest(mainDispatcher.testDispatcher) {
        val viewModel = viewModel(pending = null)

        viewModel.onAction(LoginUiAction.GoogleTokenReceived("g-token"))
        advanceUntilIdle()

        assertEquals(1, navigator.backCount)
        assertTrue(navigator.requests.isEmpty())
    }

    @Test
    fun `the loading state lasts until the backend answers`() = runTest(mainDispatcher.testDispatcher) {
        val gate = CompletableDeferred<AppResult<LoginOutcome>>()
        val slow = LoginUseCase { gate.await() }
        val viewModel = LoginViewModel(slow, navigator, pending)

        viewModel.onAction(LoginUiAction.GoogleTokenReceived("g"))
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isSubmitting)
        assertEquals(0, navigator.backCount)

        gate.complete(result)
        advanceUntilIdle()
        assertEquals(1, navigator.backCount)
    }

    @Test
    fun `an invalid Google token shows the message and stops loading`() = runTest(mainDispatcher.testDispatcher) {
        result = AppResult.Success(LoginOutcome.InvalidGoogleToken)
        val viewModel = viewModel()

        viewModel.onAction(LoginUiAction.GoogleTokenReceived("bad"))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSubmitting)
        assertEquals(UiText.Res(R.string.error_invalid_google_token_message), state.message?.text)
        assertEquals(0, navigator.backCount)
        assertTrue(navigator.requests.isEmpty())
    }

    @Test
    fun `failure shows the error message and the message can be dismissed`() = runTest(mainDispatcher.testDispatcher) {
        result = AppResult.Failure(AppError.Unknown(IllegalStateException("disk full")))
        val viewModel = viewModel()

        viewModel.onAction(LoginUiAction.GoogleTokenReceived("g"))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSubmitting)
        assertEquals(UiText.Res(R.string.ui_error_unknown_message), state.message?.text)
        assertEquals(0, navigator.backCount)

        viewModel.onAction(LoginUiAction.MessageShown)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `cancelling the Google sheet stops loading without a message`() {
        val viewModel = viewModel()
        viewModel.onAction(LoginUiAction.GoogleClicked)

        viewModel.onAction(LoginUiAction.GoogleCancelled)

        assertEquals(LoginUiState(), viewModel.uiState.value)
    }

    @Test
    fun `no Google account shows its message and stops loading`() {
        val viewModel = viewModel()
        viewModel.onAction(LoginUiAction.GoogleClicked)

        viewModel.onAction(LoginUiAction.GoogleNoAccount)

        assertFalse(viewModel.uiState.value.isSubmitting)
        assertEquals(UiText.Res(R.string.auth_no_google_account), viewModel.uiState.value.message?.text)
        assertTrue(calls.isEmpty())
    }

    @Test
    fun `a Credential Manager failure shows its message and stops loading`() {
        val viewModel = viewModel()
        viewModel.onAction(LoginUiAction.GoogleClicked)

        viewModel.onAction(LoginUiAction.GoogleFailed)

        assertFalse(viewModel.uiState.value.isSubmitting)
        assertEquals(UiText.Res(R.string.auth_google_failed), viewModel.uiState.value.message?.text)
    }

    @Test
    fun `close goes back without signing in`() {
        val viewModel = viewModel()

        viewModel.onAction(LoginUiAction.Close)

        assertEquals(1, navigator.backCount)
        assertTrue(calls.isEmpty())
    }
}
