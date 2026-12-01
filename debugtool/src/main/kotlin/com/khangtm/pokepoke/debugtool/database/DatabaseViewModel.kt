package com.khangtm.pokepoke.debugtool.database

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khangtm.pokepoke.debugtool.DebugLoad
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class DatabaseUiState(
    val databases: DebugLoad<List<String>> = DebugLoad.Loading,
    val tables: DebugLoad<List<TableInfo>> = DebugLoad.Loading,
    val rows: DebugLoad<QueryResult> = DebugLoad.Loading,
    val page: Int = 0,
    val search: String = "",
    val sql: String = "",
    /** True while [rows] shows the result of the free-form statement instead of a page of the table. */
    val isCustomQuery: Boolean = false,
)

internal sealed interface DatabaseUiAction {
    data object LoadDatabases : DatabaseUiAction
    data class OpenDatabase(val database: String) : DatabaseUiAction
    data class OpenTable(val database: String, val table: String) : DatabaseUiAction
    data class SearchChanged(val text: String) : DatabaseUiAction
    data object SubmitSearch : DatabaseUiAction
    data object NextPage : DatabaseUiAction
    data object PreviousPage : DatabaseUiAction
    data class SqlChanged(val text: String) : DatabaseUiAction
    data object RunSql : DatabaseUiAction
}

@HiltViewModel
internal class DatabaseViewModel @Inject constructor(
    private val inspector: DatabaseInspector,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DatabaseUiState())
    val uiState: StateFlow<DatabaseUiState> = _uiState.asStateFlow()

    private var database = ""
    private var table = ""
    private var job: Job? = null

    fun onAction(action: DatabaseUiAction) {
        when (action) {
            DatabaseUiAction.LoadDatabases -> launchLoad {
                _uiState.update { it.copy(databases = DebugLoad.Loaded(inspector.databases())) }
            }
            is DatabaseUiAction.OpenDatabase -> launchLoad {
                database = action.database
                _uiState.update { it.copy(tables = DebugLoad.Loading) }
                val tables = when (val outcome = inspector.tables(database)) {
                    is DbOutcome.Ok -> DebugLoad.Loaded(outcome.value)
                    is DbOutcome.Failed -> DebugLoad.Failed(outcome.message)
                }
                _uiState.update { it.copy(tables = tables) }
            }
            is DatabaseUiAction.OpenTable -> {
                database = action.database
                table = action.table
                _uiState.value = _uiState.value.copy(page = 0, search = "", sql = "", isCustomQuery = false)
                loadPage()
            }
            is DatabaseUiAction.SearchChanged -> _uiState.update { it.copy(search = action.text) }
            DatabaseUiAction.SubmitSearch -> {
                _uiState.update { it.copy(page = 0, isCustomQuery = false) }
                loadPage()
            }
            DatabaseUiAction.NextPage -> changePage(+1)
            DatabaseUiAction.PreviousPage -> changePage(-1)
            is DatabaseUiAction.SqlChanged -> _uiState.update { it.copy(sql = action.text) }
            DatabaseUiAction.RunSql -> launchLoad {
                _uiState.update { it.copy(rows = DebugLoad.Loading, isCustomQuery = true) }
                _uiState.update { it.copy(rows = inspector.query(database, it.sql).toLoad()) }
            }
        }
    }

    private fun changePage(delta: Int) {
        val state = _uiState.value
        if (state.isCustomQuery) return
        val next = state.page + delta
        val hasMore = (state.rows as? DebugLoad.Loaded)?.value?.hasMore == true
        if (next < 0 || (delta > 0 && !hasMore)) return
        _uiState.update { it.copy(page = next) }
        loadPage()
    }

    private fun loadPage() = launchLoad {
        val state = _uiState.value
        _uiState.update { it.copy(rows = DebugLoad.Loading) }
        val outcome = inspector.rows(database, table, state.page, state.search)
        _uiState.update { it.copy(rows = outcome.toLoad()) }
    }

    private fun launchLoad(block: suspend () -> Unit) {
        job?.cancel()
        job = viewModelScope.launch { block() }
    }

    private fun DbOutcome<QueryResult>.toLoad(): DebugLoad<QueryResult> = when (this) {
        is DbOutcome.Ok -> DebugLoad.Loaded(value)
        is DbOutcome.Failed -> DebugLoad.Failed(message)
    }
}
