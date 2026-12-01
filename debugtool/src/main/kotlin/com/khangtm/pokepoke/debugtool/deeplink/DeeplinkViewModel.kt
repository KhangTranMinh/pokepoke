package com.khangtm.pokepoke.debugtool.deeplink

import androidx.lifecycle.ViewModel
import com.khangtm.pokepoke.core.deeplink.DeepLinkConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

internal data class DeeplinkUiState(
    val uri: String = "",
    val samples: List<String> = emptyList(),
    val notificationDenied: Boolean = false,
)

internal sealed interface DeeplinkUiAction {
    data class UriChanged(val text: String) : DeeplinkUiAction
    data object SendNotification : DeeplinkUiAction
    data object NotificationPermissionDenied : DeeplinkUiAction
}

@HiltViewModel
internal class DeeplinkViewModel @Inject constructor(
    config: DeepLinkConfig,
    private val notifier: DebugNotifier,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DeeplinkUiState(samples = samples(config)))
    val uiState: StateFlow<DeeplinkUiState> = _uiState.asStateFlow()

    /** True when a notification can be posted now; false when the screen must ask for the permission first. */
    fun canNotify(): Boolean = notifier.canNotify()

    fun onAction(action: DeeplinkUiAction) {
        when (action) {
            is DeeplinkUiAction.UriChanged -> _uiState.update { it.copy(uri = action.text, notificationDenied = false) }
            DeeplinkUiAction.SendNotification -> {
                val sent = _uiState.value.uri.isNotBlank() && notifier.send(_uiState.value.uri.trim())
                _uiState.update { it.copy(notificationDenied = !sent && it.uri.isNotBlank()) }
            }
            DeeplinkUiAction.NotificationPermissionDenied -> _uiState.update { it.copy(notificationDenied = true) }
        }
    }

    companion object {
        /** deeplinks.md §3, with the scheme / host of the running build. */
        fun samples(config: DeepLinkConfig): List<String> {
            val scheme = config.schemes.first()
            val host = config.hosts.first()
            return listOf(
                "$scheme://home",
                "$scheme://favourite",
                "$scheme://me",
                "$scheme://pokemon/25",
                "$scheme://pokemon/133",
                "https://$host/pokemon/6",
                "https://$host/me",
                "$scheme://unknown",
            )
        }
    }
}
