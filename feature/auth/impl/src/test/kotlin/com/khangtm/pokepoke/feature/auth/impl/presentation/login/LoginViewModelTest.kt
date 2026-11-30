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
    private val calls = mutableListOf<Pair<String, String>>()
    private var result: AppResult<LoginOutcome> =
        AppResult.Success(LoginOutcome.LoggedIn(Session("admin", 1L)))
    private val login = LoginUseCase { username, password ->
        calls += username to password
        result
    }

    private fun viewModel(pending: NavRequest? = this.pending) = LoginViewModel(login, navigator, pending)

    private fun LoginViewModel.fill(username: String = "admin", password: String = "admin") {
        onAction(LoginUiAction.UsernameChanged(username))
        onAction(LoginUiAction.PasswordChanged(password))
    }

    @Test
    fun `starts empty and cannot submit`() {
        val state = viewModel().uiState.value

        assertEquals(LoginUiState(), state)
        assertFalse(state.canSubmit)
    }

    @Test
    fun `can submit needs a non-blank username and a password`() {
        val viewModel = viewModel()

        viewModel.onAction(LoginUiAction.UsernameChanged("   "))
        viewModel.onAction(LoginUiAction.PasswordChanged("x"))
        assertFalse(viewModel.uiState.value.canSubmit)

        viewModel.onAction(LoginUiAction.UsernameChanged("admin"))
        assertTrue(viewModel.uiState.value.canSubmit)

        viewModel.onAction(LoginUiAction.PasswordChanged(""))
        assertFalse(viewModel.uiState.value.canSubmit)
    }

    @Test
    fun `toggle password visibility flips the flag`() {
        val viewModel = viewModel()

        viewModel.onAction(LoginUiAction.TogglePasswordVisibility)
        assertTrue(viewModel.uiState.value.isPasswordVisible)
        viewModel.onAction(LoginUiAction.TogglePasswordVisibility)
        assertFalse(viewModel.uiState.value.isPasswordVisible)
    }

    @Test
    fun `submit without valid input does nothing`() = runTest(mainDispatcher.testDispatcher) {
        val viewModel = viewModel()

        viewModel.onAction(LoginUiAction.Submit)
        advanceUntilIdle()

        assertTrue(calls.isEmpty())
        assertFalse(viewModel.uiState.value.isSubmitting)
    }

    @Test
    fun `logged in goes back then runs the pending request`() = runTest(mainDispatcher.testDispatcher) {
        val viewModel = viewModel()
        viewModel.fill()

        viewModel.onAction(LoginUiAction.Submit)
        assertTrue(viewModel.uiState.value.isSubmitting)
        advanceUntilIdle()

        assertEquals(listOf("admin" to "admin"), calls)
        assertEquals(1, navigator.backCount)
        assertEquals(listOf<NavRequest>(pending), navigator.requests)
        assertEquals(listOf(TestNavKey(1), TestNavKey(25)), navigator.backStack.toList())
    }

    @Test
    fun `logged in without a pending request only goes back`() = runTest(mainDispatcher.testDispatcher) {
        val viewModel = viewModel(pending = null)
        viewModel.fill()

        viewModel.onAction(LoginUiAction.Submit)
        advanceUntilIdle()

        assertEquals(1, navigator.backCount)
        assertTrue(navigator.requests.isEmpty())
    }

    @Test
    fun `the typed username is passed as it is, the use case trims it`() = runTest(mainDispatcher.testDispatcher) {
        val viewModel = viewModel()
        viewModel.fill(username = " admin ")

        viewModel.onAction(LoginUiAction.Submit)
        advanceUntilIdle()

        assertEquals(listOf(" admin " to "admin"), calls)
    }

    @Test
    fun `invalid credentials show the error and stop submitting`() = runTest(mainDispatcher.testDispatcher) {
        result = AppResult.Success(LoginOutcome.InvalidCredentials)
        val viewModel = viewModel()
        viewModel.fill(password = "wrong")

        viewModel.onAction(LoginUiAction.Submit)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.showInvalidCredentials)
        assertFalse(state.isSubmitting)
        assertNull(state.message)
        assertEquals(0, navigator.backCount)
        assertTrue(navigator.requests.isEmpty())
    }

    @Test
    fun `editing a field clears the invalid credentials error`() = runTest(mainDispatcher.testDispatcher) {
        result = AppResult.Success(LoginOutcome.InvalidCredentials)
        val viewModel = viewModel()
        viewModel.fill(password = "wrong")
        viewModel.onAction(LoginUiAction.Submit)
        advanceUntilIdle()

        viewModel.onAction(LoginUiAction.PasswordChanged("admin"))
        assertFalse(viewModel.uiState.value.showInvalidCredentials)

        viewModel.onAction(LoginUiAction.Submit)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showInvalidCredentials)
        viewModel.onAction(LoginUiAction.UsernameChanged("admin2"))
        assertFalse(viewModel.uiState.value.showInvalidCredentials)
    }

    @Test
    fun `failure shows a message and the message can be dismissed`() = runTest(mainDispatcher.testDispatcher) {
        result = AppResult.Failure(AppError.Unknown(IllegalStateException("disk full")))
        val viewModel = viewModel()
        viewModel.fill()

        viewModel.onAction(LoginUiAction.Submit)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSubmitting)
        assertFalse(state.showInvalidCredentials)
        assertEquals(UiText.Res(R.string.ui_error_unknown_message), state.message?.text)
        assertEquals(0, navigator.backCount)

        viewModel.onAction(LoginUiAction.MessageShown)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `submitting twice only logs in once`() = runTest(mainDispatcher.testDispatcher) {
        val viewModel = viewModel()
        viewModel.fill()

        viewModel.onAction(LoginUiAction.Submit)
        viewModel.onAction(LoginUiAction.Submit)
        advanceUntilIdle()

        assertEquals(1, calls.size)
    }

    @Test
    fun `close goes back without logging in`() {
        val viewModel = viewModel()

        viewModel.onAction(LoginUiAction.Close)

        assertEquals(1, navigator.backCount)
        assertTrue(calls.isEmpty())
    }
}
