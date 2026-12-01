package com.khangtm.pokepoke.debugtool.database

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.khangtm.pokepoke.debugtool.DebugEmpty
import com.khangtm.pokepoke.debugtool.DebugLoad
import com.khangtm.pokepoke.debugtool.DebugLoadContent
import com.khangtm.pokepoke.debugtool.DebugScaffold
import com.khangtm.pokepoke.debugtool.R
import com.khangtm.pokepoke.ui.designsystem.PokeListItem
import com.khangtm.pokepoke.ui.designsystem.PokeSearchField
import com.khangtm.pokepoke.ui.designsystem.PokeSpacing
import com.khangtm.pokepoke.ui.designsystem.PokeTextButton

@Composable
internal fun TableListScreen(
    database: String,
    tables: DebugLoad<List<TableInfo>>,
    onOpen: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DebugScaffold(database, onBack = onBack, modifier = modifier) { padding ->
        DebugLoadContent(tables, Modifier.padding(padding)) { list ->
            if (list.isEmpty()) {
                DebugEmpty(Modifier.padding(padding))
            } else {
                LazyColumn(Modifier.padding(padding)) {
                    itemsIndexed(list, key = { _, table -> table.name }) { _, table ->
                        PokeListItem(
                            headline = table.name,
                            supporting = stringResource(R.string.debugtool_db_rows, table.rowCount),
                            onClick = { onOpen(table.name) },
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
internal fun TableRowsScreen(
    table: String,
    state: DatabaseUiState,
    onAction: (DatabaseUiAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DebugScaffold(table, onBack = onBack, modifier = modifier) { padding ->
        Column(Modifier.padding(padding)) {
            PokeSearchField(
                query = state.search,
                onQueryChange = { onAction(DatabaseUiAction.SearchChanged(it)) },
                onSearch = { onAction(DatabaseUiAction.SubmitSearch) },
                onClear = {
                    onAction(DatabaseUiAction.SearchChanged(""))
                    onAction(DatabaseUiAction.SubmitSearch)
                },
                placeholder = stringResource(R.string.debugtool_db_search),
                modifier = Modifier.fillMaxWidth().padding(horizontal = PokeSpacing.md, vertical = PokeSpacing.sm),
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = PokeSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(PokeSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = state.sql,
                    onValueChange = { onAction(DatabaseUiAction.SqlChanged(it)) },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text(stringResource(R.string.debugtool_db_sql)) },
                    singleLine = true,
                )
                PokeTextButton(stringResource(R.string.debugtool_db_run), onClick = { onAction(DatabaseUiAction.RunSql) })
            }
            if (!state.isCustomQuery) {
                PageBar(state, onAction)
            }
            DebugLoadContent(state.rows) { result ->
                if (result.columns.isEmpty()) DebugEmpty() else ResultGrid(result)
            }
        }
    }
}

@Composable
private fun PageBar(state: DatabaseUiState, onAction: (DatabaseUiAction) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = PokeSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(PokeSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PokeTextButton(stringResource(R.string.debugtool_db_previous), onClick = { onAction(DatabaseUiAction.PreviousPage) })
        Text(
            stringResource(R.string.debugtool_db_page, state.page + 1),
            Modifier.weight(1f),
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
        )
        PokeTextButton(stringResource(R.string.debugtool_db_next), onClick = { onAction(DatabaseUiAction.NextPage) })
    }
}

private val CellWidth = 140.dp

/** Table scrolling in both directions: the rows scroll vertically, the whole grid horizontally. */
@Composable
private fun ResultGrid(result: QueryResult) {
    Column(Modifier.horizontalScroll(rememberScrollState())) {
        GridRow(result.columns, header = true)
        HorizontalDivider()
        LazyColumn {
            itemsIndexed(result.rows) { _, row ->
                GridRow(row.map { it ?: stringResource(R.string.debugtool_db_null) }, header = false)
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun GridRow(cells: List<String>, header: Boolean) {
    Row(if (header) Modifier.background(MaterialTheme.colorScheme.surfaceVariant) else Modifier) {
        cells.forEach { cell ->
            Text(
                cell,
                modifier = Modifier.width(CellWidth).padding(horizontal = PokeSpacing.sm, vertical = PokeSpacing.xs),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = if (header) FontWeight.Bold else FontWeight.Normal,
            )
        }
    }
}
