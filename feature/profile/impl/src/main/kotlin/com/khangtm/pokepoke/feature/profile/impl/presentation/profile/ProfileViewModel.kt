package com.khangtm.pokepoke.feature.profile.impl.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.core.navigation.Navigator
import com.khangtm.pokepoke.feature.auth.api.AuthState
import com.khangtm.pokepoke.feature.auth.api.LoginNavKey
import com.khangtm.pokepoke.feature.auth.api.LogoutUseCase
import com.khangtm.pokepoke.feature.auth.api.ObserveAuthStateUseCase
import com.khangtm.pokepoke.feature.auth.api.RefreshAccountUseCase
import com.khangtm.pokepoke.feature.profile.api.ProfileNavKey
import com.khangtm.pokepoke.feature.profile.api.SessionsNavKey
import com.khangtm.pokepoke.feature.profile.impl.domain.AppLanguage
import com.khangtm.pokepoke.feature.profile.impl.domain.GetAppLanguageUseCase
import com.khangtm.pokepoke.feature.profile.impl.domain.GetAppVersionUseCase
import com.khangtm.pokepoke.feature.profile.impl.domain.SetAppLanguageUseCase
import com.khangtm.pokepoke.ui.common.UiMessage
import com.khangtm.pokepoke.ui.translation.R
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class ProfileViewModel @Inject constructor(
    observeAuthState: ObserveAuthStateUseCase,
    private val logout: LogoutUseCase,
    private val refreshAccount: RefreshAccountUseCase,
    getAppLanguage: GetAppLanguageUseCase,
    private val setAppLanguage: SetAppLanguageUseCase,
    getAppVersion: GetAppVersionUseCase,
    private val navigator: Navigator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ProfileUiState(
            language = when (val result = getAppLanguage()) {
                is AppResult.Success -> result.value
                is AppResult.Failure -> AppLanguage.SYSTEM
            },
            appVersion = when (val result = getAppVersion()) {
                is AppResult.Success -> "${result.value.name} (${result.value.code})"
                is AppResult.Failure -> ""
            },
        ),
    )
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    /** The account was refreshed since the tab turned "signed in": the stored data changing must not refresh again. */
    private var accountRefreshed = false

    init {
        viewModelScope.launch {
            observeAuthState().collect { result ->
                val auth = when (result) {
                    is AppResult.Success -> result.value
                    is AppResult.Failure -> AuthState.LoggedOut
                }
                _uiState.update { it.copy(auth = auth) }
                if (auth is AuthState.LoggedIn && !accountRefreshed) {
                    accountRefreshed = true
                    refreshAccountInBackground()
                } else if (auth == AuthState.LoggedOut) {
                    accountRefreshed = false
                }
            }
        }
    }

    /** The stored name / email are shown meanwhile and kept on failure, so the result is not needed. */
    private fun refreshAccountInBackground() {
        viewModelScope.launch { refreshAccount() }
    }

    fun onAction(action: ProfileUiAction) {
        when (action) {
            ProfileUiAction.Login -> navigator.execute(NavRequest.Push(LoginNavKey(pending = null)))
            ProfileUiAction.OpenSessions -> navigator.execute(NavRequest.Push(SessionsNavKey))
            ProfileUiAction.OpenLanguagePicker -> _uiState.update { it.copy(showLanguagePicker = true) }
            is ProfileUiAction.SelectLanguage -> selectLanguage(action.language)
            ProfileUiAction.DismissLanguagePicker -> _uiState.update { it.copy(showLanguagePicker = false) }
            ProfileUiAction.Logout -> _uiState.update { it.copy(showLogoutConfirm = true) }
            ProfileUiAction.ConfirmLogout -> confirmLogout()
            ProfileUiAction.DismissLogout -> _uiState.update { it.copy(showLogoutConfirm = false) }
            ProfileUiAction.MessageShown -> _uiState.update { it.copy(message = null) }
        }
    }

    private fun selectLanguage(language: AppLanguage) {
        when (setAppLanguage(language)) {
            is AppResult.Success -> _uiState.update { it.copy(language = language, showLanguagePicker = false) }
            is AppResult.Failure -> _uiState.update {
                it.copy(showLanguagePicker = false, message = UiMessage(R.string.profile_language_error))
            }
        }
    }

    private fun confirmLogout() {
        _uiState.update { it.copy(showLogoutConfirm = false) }
        viewModelScope.launch {
            val result = logout()
            // The session is cleared first, so the tab is reset whatever else failed.
            navigator.execute(NavRequest.ResetTo(listOf(ProfileNavKey)))
            if (result is AppResult.Failure) {
                _uiState.update { it.copy(message = UiMessage(R.string.profile_logout_error)) }
            }
        }
    }
}
