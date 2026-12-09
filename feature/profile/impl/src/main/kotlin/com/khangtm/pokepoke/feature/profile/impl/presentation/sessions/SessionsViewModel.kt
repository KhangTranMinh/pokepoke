package com.khangtm.pokepoke.feature.profile.impl.presentation.sessions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.core.navigation.Navigator
import com.khangtm.pokepoke.feature.auth.api.AuthState
import com.khangtm.pokepoke.feature.auth.api.GetSessionsUseCase
import com.khangtm.pokepoke.feature.auth.api.ObserveAuthStateUseCase
import com.khangtm.pokepoke.feature.auth.api.RevokeSessionUseCase
import com.khangtm.pokepoke.feature.profile.api.ProfileNavKey
import com.khangtm.pokepoke.ui.common.UiMessage
import com.khangtm.pokepoke.ui.common.toUiMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class SessionsViewModel @Inject constructor(
    private val getSessions: GetSessionsUseCase,
    private val revokeSession: RevokeSessionUseCase,
    observeAuthState: ObserveAuthStateUseCase,
    private val navigator: Navigator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SessionsUiState())
    val uiState: StateFlow<SessionsUiState> = _uiState.asStateFlow()

    init {
        // The backend answering 401 signs this device out locally (T25c): nothing here can work any more.
        viewModelScope.launch {
            observeAuthState().collect { result ->
                val auth = (result as? AppResult.Success)?.value
                if (auth == AuthState.LoggedOut || result is AppResult.Failure) {
                    navigator.execute(NavRequest.ResetTo(listOf(ProfileNavKey)))
                }
            }
        }
        load()
    }

    fun onAction(action: SessionsUiAction) {
        when (action) {
            SessionsUiAction.Back -> navigator.goBack()
            SessionsUiAction.Retry -> {
                _uiState.update { it.copy(content = SessionsContent.Loading) }
                load()
            }
            is SessionsUiAction.Revoke -> if (!action.session.isCurrent) _uiState.update { it.copy(confirmRevoke = action.session) }
            SessionsUiAction.ConfirmRevoke -> confirmRevoke()
            SessionsUiAction.DismissRevoke -> _uiState.update { it.copy(confirmRevoke = null) }
            SessionsUiAction.MessageShown -> _uiState.update { it.copy(message = null) }
        }
    }

    private fun load() {
        viewModelScope.launch {
            val content = when (val result = getSessions()) {
                is AppResult.Success ->
                    if (result.value.isEmpty()) SessionsContent.Empty else SessionsContent.Items(result.value)
                is AppResult.Failure -> SessionsContent.Error(result.error)
            }
            _uiState.update { it.copy(content = content) }
        }
    }

    private fun confirmRevoke() {
        val target = _uiState.value.confirmRevoke ?: return
        if (_uiState.value.revokingId != null) return
        _uiState.update { it.copy(confirmRevoke = null, revokingId = target.id) }
        viewModelScope.launch {
            when (val result = revokeSession(target.id)) {
                is AppResult.Success -> {
                    // Gone from the list at once; the server's list then replaces it (silently: no spinner, no error).
                    _uiState.update { it.copy(content = it.content.without(target.id), revokingId = null) }
                    reload()
                }
                is AppResult.Failure -> _uiState.update { it.copy(revokingId = null, message = result.error.toUiMessage()) }
            }
        }
    }

    private suspend fun reload() {
        val result = getSessions()
        if (result is AppResult.Success) {
            val content = if (result.value.isEmpty()) SessionsContent.Empty else SessionsContent.Items(result.value)
            _uiState.update { it.copy(content = content) }
        }
    }

    private fun SessionsContent.without(sessionId: String): SessionsContent = when (this) {
        is SessionsContent.Items -> copy(sessions = sessions.filterNot { it.id == sessionId })
            .let { if (it.sessions.isEmpty()) SessionsContent.Empty else it }
        else -> this
    }
}
