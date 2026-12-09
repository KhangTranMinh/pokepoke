package com.khangtm.pokepoke.feature.auth.impl.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.core.navigation.Navigator
import com.khangtm.pokepoke.feature.auth.impl.domain.LoginOutcome
import com.khangtm.pokepoke.feature.auth.impl.domain.LoginUseCase
import com.khangtm.pokepoke.ui.common.UiMessage
import com.khangtm.pokepoke.ui.common.toUiMessage
import com.khangtm.pokepoke.ui.translation.R
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = LoginViewModel.Factory::class)
internal class LoginViewModel @AssistedInject constructor(
    private val login: LoginUseCase,
    private val navigator: Navigator,
    @Assisted private val pending: NavRequest?,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(pending: NavRequest?): LoginViewModel
    }

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onAction(action: LoginUiAction) {
        when (action) {
            LoginUiAction.GoogleClicked -> _uiState.update { it.copy(isSubmitting = true) }
            is LoginUiAction.GoogleTokenReceived -> submit(action.idToken)
            LoginUiAction.GoogleCancelled -> _uiState.update { it.copy(isSubmitting = false) }
            LoginUiAction.GoogleNoAccount -> showMessage(R.string.auth_no_google_account)
            LoginUiAction.GoogleFailed -> showMessage(R.string.auth_google_failed)
            LoginUiAction.Close -> navigator.goBack()
            LoginUiAction.MessageShown -> _uiState.update { it.copy(message = null) }
        }
    }

    private fun showMessage(textRes: Int) =
        _uiState.update { it.copy(isSubmitting = false, message = UiMessage(textRes)) }

    private fun submit(idToken: String) {
        _uiState.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            when (val result = login(idToken)) {
                is AppResult.Success -> when (result.value) {
                    is LoginOutcome.LoggedIn -> {
                        // Leave the login screen, then continue with what the user wanted to open.
                        navigator.goBack()
                        pending?.let(navigator::execute)
                    }
                    LoginOutcome.InvalidGoogleToken -> showMessage(R.string.error_invalid_google_token_message)
                }
                is AppResult.Failure ->
                    _uiState.update { it.copy(isSubmitting = false, message = result.error.toUiMessage()) }
            }
        }
    }
}
