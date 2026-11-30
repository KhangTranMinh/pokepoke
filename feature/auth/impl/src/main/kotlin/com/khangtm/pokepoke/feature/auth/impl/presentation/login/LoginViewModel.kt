package com.khangtm.pokepoke.feature.auth.impl.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.core.navigation.Navigator
import com.khangtm.pokepoke.feature.auth.impl.domain.LoginOutcome
import com.khangtm.pokepoke.feature.auth.impl.domain.LoginUseCase
import com.khangtm.pokepoke.ui.common.toUiMessage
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
            is LoginUiAction.UsernameChanged ->
                _uiState.update { it.copy(username = action.value, showInvalidCredentials = false) }
            is LoginUiAction.PasswordChanged ->
                _uiState.update { it.copy(password = action.value, showInvalidCredentials = false) }
            LoginUiAction.TogglePasswordVisibility ->
                _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
            LoginUiAction.Submit -> submit()
            LoginUiAction.Close -> navigator.goBack()
            LoginUiAction.MessageShown -> _uiState.update { it.copy(message = null) }
        }
    }

    private fun submit() {
        val current = _uiState.value
        if (!current.canSubmit) return
        _uiState.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            when (val result = login(current.username, current.password)) {
                is AppResult.Success -> when (result.value) {
                    is LoginOutcome.LoggedIn -> {
                        // Leave the login screen, then continue with what the user wanted to open.
                        navigator.goBack()
                        pending?.let(navigator::execute)
                    }
                    LoginOutcome.InvalidCredentials ->
                        _uiState.update { it.copy(isSubmitting = false, showInvalidCredentials = true) }
                }
                is AppResult.Failure ->
                    _uiState.update { it.copy(isSubmitting = false, message = result.error.toUiMessage()) }
            }
        }
    }
}
