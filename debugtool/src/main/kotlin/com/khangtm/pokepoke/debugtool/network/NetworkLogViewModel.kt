package com.khangtm.pokepoke.debugtool.network

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

internal data class NetworkLogUiState(
    /** Every recorded call, oldest first. */
    val entries: List<NetworkLogEntry> = emptyList(),
    val filter: String = "",
) {
    /** Newest first, only the URLs that contain [filter]. */
    val visible: List<NetworkLogEntry>
        get() = entries.asReversed().filter { filter.isBlank() || it.url.contains(filter.trim(), ignoreCase = true) }

    fun entry(id: Long): NetworkLogEntry? = entries.firstOrNull { it.id == id }
}

internal sealed interface NetworkLogUiAction {
    data class FilterChanged(val text: String) : NetworkLogUiAction
    data object Clear : NetworkLogUiAction
}

@HiltViewModel
internal class NetworkLogViewModel @Inject constructor(
    private val store: NetworkLogStore,
) : ViewModel() {

    private val filter = MutableStateFlow("")

    val uiState: StateFlow<NetworkLogUiState> = combine(store.entries, filter) { entries, filter ->
        NetworkLogUiState(entries, filter)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), NetworkLogUiState())

    fun onAction(action: NetworkLogUiAction) {
        when (action) {
            is NetworkLogUiAction.FilterChanged -> filter.value = action.text
            NetworkLogUiAction.Clear -> store.clear()
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
