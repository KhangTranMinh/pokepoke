package com.khangtm.pokepoke.debugtool.storage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khangtm.pokepoke.core.storage.api.KeyValueStoreFactory
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal data class StorageEntry(val key: String, val type: String, val value: String)

internal data class StorageUiState(
    val stores: List<String> = emptyList(),
    val entries: List<StorageEntry> = emptyList(),
)

internal sealed interface StorageUiAction {
    data object LoadStores : StorageUiAction
    data class OpenStore(val name: String) : StorageUiAction
}

@HiltViewModel
internal class StorageViewModel @Inject constructor(
    private val factory: KeyValueStoreFactory,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StorageUiState())
    val uiState: StateFlow<StorageUiState> = _uiState.asStateFlow()
    private var job: Job? = null

    fun onAction(action: StorageUiAction) {
        when (action) {
            StorageUiAction.LoadStores -> _uiState.value = _uiState.value.copy(stores = factory.storeNames())
            is StorageUiAction.OpenStore -> {
                job?.cancel()
                _uiState.value = _uiState.value.copy(entries = emptyList())
                job = viewModelScope.launch {
                    factory.create(action.name).observeAll().collect { all ->
                        val entries = all.map { (key, value) -> StorageEntry(key, value::class.simpleName.orEmpty(), value.toString()) }
                        _uiState.value = _uiState.value.copy(entries = entries.sortedBy { it.key })
                    }
                }
            }
        }
    }
}
