package com.khangtm.pokepoke.feature.push.impl.permission

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.feature.push.impl.domain.MarkNotificationPermissionAskedUseCase
import com.khangtm.pokepoke.feature.push.impl.domain.ShouldRequestNotificationPermissionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class PushPermissionViewModel @Inject constructor(
    private val shouldRequest: ShouldRequestNotificationPermissionUseCase,
    private val markAsked: MarkNotificationPermissionAskedUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PushPermissionUiState())
    val uiState: StateFlow<PushPermissionUiState> = _uiState.asStateFlow()

    fun onAction(action: PushPermissionUiAction) {
        when (action) {
            is PushPermissionUiAction.Evaluate -> evaluate(action)
            PushPermissionUiAction.Answered -> viewModelScope.launch {
                // The flag is written after the answer. If it cannot be written the dialog may come once more next launch.
                markAsked()
                _uiState.update { it.copy(isRequesting = false) }
            }
        }
    }

    private fun evaluate(action: PushPermissionUiAction.Evaluate) {
        if (_uiState.value.isRequesting) return
        viewModelScope.launch {
            val result = shouldRequest(action.isNavigationBarVisible, action.isGranted)
            if (result is AppResult.Success && result.value) _uiState.update { it.copy(isRequesting = true) }
        }
    }
}
