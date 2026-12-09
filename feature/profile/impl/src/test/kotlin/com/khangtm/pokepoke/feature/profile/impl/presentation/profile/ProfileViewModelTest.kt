package com.khangtm.pokepoke.feature.profile.impl.presentation.profile

import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.common.AppVersion
import com.khangtm.pokepoke.core.navigation.FakeNavigator
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.core.testing.MainDispatcherRule
import com.khangtm.pokepoke.feature.auth.api.AuthState
import com.khangtm.pokepoke.feature.auth.api.FakeAuthSession
import com.khangtm.pokepoke.feature.auth.api.LoginNavKey
import com.khangtm.pokepoke.feature.auth.api.RefreshAccountUseCase
import com.khangtm.pokepoke.feature.auth.api.Session
import com.khangtm.pokepoke.feature.profile.api.ProfileNavKey
import com.khangtm.pokepoke.feature.profile.api.SessionsNavKey
import com.khangtm.pokepoke.feature.profile.impl.domain.AppLanguage
import com.khangtm.pokepoke.feature.profile.impl.domain.GetAppLanguageUseCase
import com.khangtm.pokepoke.feature.profile.impl.domain.GetAppVersionUseCase
import com.khangtm.pokepoke.feature.profile.impl.domain.SetAppLanguageUseCase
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

class ProfileViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val session = FakeAuthSession()
    private var language: AppResult<AppLanguage> = AppResult.Success(AppLanguage.SYSTEM)
    private var setResult: AppResult<Unit> = AppResult.Success(Unit)
    private val setCalls = mutableListOf<AppLanguage>()
    private var version: AppResult<AppVersion> = AppResult.Success(AppVersion("1.0.0", 1))
    private val navigator = FakeNavigator(initialStack = listOf(ProfileNavKey))
    private var refreshResult: AppResult<Unit> = AppResult.Success(Unit)
    private var refreshCount = 0
    private val user = Session("u1", "ash@example.com", "Ash Ketchum", 1_000L)

    private fun viewModel() = ProfileViewModel(
        observeAuthState = session.observeAuthState,
        logout = session.logout,
        refreshAccount = RefreshAccountUseCase {
            refreshCount++
            refreshResult
        },
        getAppLanguage = GetAppLanguageUseCase { language },
        setAppLanguage = SetAppLanguageUseCase {
            setCalls += it
            setResult
        },
        getAppVersion = GetAppVersionUseCase { version },
        navigator = navigator,
    )

    @Test
    fun `auth is null until the first emission`() = runTest {
        val vm = viewModel()

        assertNull(vm.uiState.value.auth)
        advanceUntilIdle()
        assertEquals(AuthState.LoggedOut, vm.uiState.value.auth)
    }

    @Test
    fun `LoggedIn is shown`() = runTest {
        session.state.value = AppResult.Success(AuthState.LoggedIn(user))
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(AuthState.LoggedIn(user), vm.uiState.value.auth)
    }

    @Test
    fun `an auth failure is treated as LoggedOut`() = runTest {
        session.state.value = AppResult.Failure(AppError.Unknown())
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(AuthState.LoggedOut, vm.uiState.value.auth)
    }

    @Test
    fun `login and logout emissions update the state`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        session.state.value = AppResult.Success(AuthState.LoggedIn(user))
        advanceUntilIdle()
        assertEquals(AuthState.LoggedIn(user), vm.uiState.value.auth)

        session.state.value = AppResult.Success(AuthState.LoggedOut)
        advanceUntilIdle()
        assertEquals(AuthState.LoggedOut, vm.uiState.value.auth)
    }

    @Test
    fun `language and version are read at start`() = runTest {
        language = AppResult.Success(AppLanguage.VIETNAMESE)
        version = AppResult.Success(AppVersion("2.1.0", 7))
        val vm = viewModel()

        assertEquals(AppLanguage.VIETNAMESE, vm.uiState.value.language)
        assertEquals("2.1.0 (7)", vm.uiState.value.appVersion)
    }

    @Test
    fun `language and version failures fall back to defaults`() = runTest {
        language = AppResult.Failure(AppError.Unknown())
        version = AppResult.Failure(AppError.Unknown())
        val vm = viewModel()

        assertEquals(AppLanguage.SYSTEM, vm.uiState.value.language)
        assertEquals("", vm.uiState.value.appVersion)
    }

    @Test
    fun `signed in refreshes the account once, even when the stored session changes`() = runTest {
        session.state.value = AppResult.Success(AuthState.LoggedIn(user))
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(1, refreshCount)

        // The refresh itself rewrites the stored name: the auth state emits again, no second request.
        val renamed = user.copy(displayName = "Ash K.")
        session.state.value = AppResult.Success(AuthState.LoggedIn(renamed))
        advanceUntilIdle()

        assertEquals(1, refreshCount)
        assertEquals(AuthState.LoggedIn(renamed), vm.uiState.value.auth)
    }

    @Test
    fun `a failed account refresh is ignored and the stored data stays`() = runTest {
        refreshResult = AppResult.Failure(AppError.NoConnection)
        session.state.value = AppResult.Success(AuthState.LoggedIn(user))
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(1, refreshCount)
        assertEquals(AuthState.LoggedIn(user), vm.uiState.value.auth)
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun `signed out does not refresh, signing in later does`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(0, refreshCount)

        session.state.value = AppResult.Success(AuthState.LoggedIn(user))
        advanceUntilIdle()

        assertEquals(1, refreshCount)
        assertEquals(AuthState.LoggedIn(user), vm.uiState.value.auth)
    }

    @Test
    fun `OpenSessions pushes the sessions screen`() = runTest {
        val vm = viewModel()

        vm.onAction(ProfileUiAction.OpenSessions)

        assertEquals(listOf<NavRequest>(NavRequest.Push(SessionsNavKey)), navigator.requests)
    }

    @Test
    fun `Login pushes the login screen with no pending request`() = runTest {
        val vm = viewModel()

        vm.onAction(ProfileUiAction.Login)

        assertEquals(listOf<NavRequest>(NavRequest.Push(LoginNavKey(pending = null))), navigator.requests)
    }

    @Test
    fun `the language picker opens and dismisses`() = runTest {
        val vm = viewModel()

        vm.onAction(ProfileUiAction.OpenLanguagePicker)
        assertTrue(vm.uiState.value.showLanguagePicker)

        vm.onAction(ProfileUiAction.DismissLanguagePicker)
        assertFalse(vm.uiState.value.showLanguagePicker)
    }

    @Test
    fun `SelectLanguage success updates the language and closes the picker`() = runTest {
        val vm = viewModel()
        vm.onAction(ProfileUiAction.OpenLanguagePicker)

        vm.onAction(ProfileUiAction.SelectLanguage(AppLanguage.ENGLISH))

        assertEquals(listOf(AppLanguage.ENGLISH), setCalls)
        assertEquals(AppLanguage.ENGLISH, vm.uiState.value.language)
        assertFalse(vm.uiState.value.showLanguagePicker)
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun `SelectLanguage failure keeps the language and shows a message`() = runTest {
        setResult = AppResult.Failure(AppError.Unknown())
        val vm = viewModel()
        vm.onAction(ProfileUiAction.OpenLanguagePicker)

        vm.onAction(ProfileUiAction.SelectLanguage(AppLanguage.ENGLISH))

        assertEquals(AppLanguage.SYSTEM, vm.uiState.value.language)
        assertFalse(vm.uiState.value.showLanguagePicker)
        assertEquals(UiText.Res(R.string.profile_language_error, emptyList()), vm.uiState.value.message?.text)
    }

    @Test
    fun `Logout asks for confirmation and DismissLogout cancels without logging out`() = runTest {
        val vm = viewModel()

        vm.onAction(ProfileUiAction.Logout)
        assertTrue(vm.uiState.value.showLogoutConfirm)

        vm.onAction(ProfileUiAction.DismissLogout)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.showLogoutConfirm)
        assertEquals(0, session.logoutCount)
        assertTrue(navigator.requests.isEmpty())
    }

    @Test
    fun `ConfirmLogout closes the dialog, logs out and resets to the profile tab`() = runTest {
        session.state.value = AppResult.Success(AuthState.LoggedIn(user))
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(ProfileUiAction.Logout)

        vm.onAction(ProfileUiAction.ConfirmLogout)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.showLogoutConfirm)
        assertEquals(1, session.logoutCount)
        assertEquals(listOf<NavRequest>(NavRequest.ResetTo(listOf(ProfileNavKey))), navigator.requests)
        assertEquals(AuthState.LoggedOut, vm.uiState.value.auth)
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun `ConfirmLogout failure still resets and shows a message`() = runTest {
        session.logoutResult = AppResult.Failure(AppError.Unknown())
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(ProfileUiAction.ConfirmLogout)
        advanceUntilIdle()

        assertEquals(listOf<NavRequest>(NavRequest.ResetTo(listOf(ProfileNavKey))), navigator.requests)
        assertEquals(UiText.Res(R.string.profile_logout_error, emptyList()), vm.uiState.value.message?.text)
    }

    @Test
    fun `MessageShown clears the message`() = runTest {
        setResult = AppResult.Failure(AppError.Unknown())
        val vm = viewModel()
        vm.onAction(ProfileUiAction.SelectLanguage(AppLanguage.ENGLISH))

        vm.onAction(ProfileUiAction.MessageShown)

        assertNull(vm.uiState.value.message)
    }
}
