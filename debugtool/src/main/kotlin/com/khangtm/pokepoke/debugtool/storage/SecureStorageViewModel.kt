package com.khangtm.pokepoke.debugtool.storage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khangtm.pokepoke.core.securestorage.api.SecureStorage
import com.khangtm.pokepoke.core.securestorage.api.SecureStorageFactory
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal data class SecureStorageUiState(
    val stores: List<String> = emptyList(),
    val keys: List<String> = emptyList(),
    /** Values the user asked to see; every other value is masked. */
    val revealed: Map<String, String> = emptyMap(),
)

internal sealed interface SecureStorageUiAction {
    data object LoadStores : SecureStorageUiAction
    data class OpenStore(val name: String) : SecureStorageUiAction
    /** Shows the value of [key], or masks it again when it is already shown. */
    data class ToggleValue(val key: String) : SecureStorageUiAction
}

@HiltViewModel
internal class SecureStorageViewModel @Inject constructor(
    private val factory: SecureStorageFactory,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SecureStorageUiState())
    val uiState: StateFlow<SecureStorageUiState> = _uiState.asStateFlow()
    private var store: SecureStorage? = null
    private var job: Job? = null

    fun onAction(action: SecureStorageUiAction) {
        when (action) {
            SecureStorageUiAction.LoadStores -> _uiState.value = _uiState.value.copy(stores = factory.storeNames())
            is SecureStorageUiAction.OpenStore -> {
                job?.cancel()
                val opened = factory.create(action.name)
                store = opened
                _uiState.value = _uiState.value.copy(keys = emptyList(), revealed = emptyMap())
                job = viewModelScope.launch {
                    opened.observeKeys().collect { keys ->
                        _uiState.value = _uiState.value.copy(keys = keys.sorted())
                    }
                }
            }
            is SecureStorageUiAction.ToggleValue -> toggle(action.key)
        }
    }

    private fun toggle(key: String) {
        val current = _uiState.value
        if (key in current.revealed) {
            _uiState.value = current.copy(revealed = current.revealed - key)
            return
        }
        val opened = store ?: return
        viewModelScope.launch {
            // A debug screen: show the failure in place of the value instead of crashing the tool.
            val value = try {
                opened.get(key) ?: ""
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "<error: ${e.message}>"
            }
            _uiState.value = _uiState.value.let { it.copy(revealed = it.revealed + (key to value)) }
        }
    }
}
