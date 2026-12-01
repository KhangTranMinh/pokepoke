package com.khangtm.pokepoke.debugtool.storage

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.khangtm.pokepoke.debugtool.DebugEmpty
import com.khangtm.pokepoke.debugtool.DebugScaffold
import com.khangtm.pokepoke.debugtool.R
import com.khangtm.pokepoke.ui.designsystem.PokeSpacing

@Composable
internal fun StorageEntriesScreen(
    store: String,
    entries: List<StorageEntry>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DebugScaffold(store, onBack = onBack, modifier = modifier) { padding ->
        if (entries.isEmpty()) {
            DebugEmpty(Modifier.padding(padding))
        } else {
            SelectionContainer {
                LazyColumn(Modifier.padding(padding)) {
                    items(entries, key = { it.key }) { entry ->
                        EntryRow(entry.key, entry.value, entry.type, onClick = null)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SecureEntriesScreen(
    store: String,
    state: SecureStorageUiState,
    onAction: (SecureStorageUiAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DebugScaffold(store, onBack = onBack, modifier = modifier) { padding ->
        if (state.keys.isEmpty()) {
            DebugEmpty(Modifier.padding(padding))
        } else {
            val masked = stringResource(R.string.debugtool_secure_masked)
            LazyColumn(Modifier.padding(padding)) {
                items(state.keys, key = { it }) { key ->
                    EntryRow(key, state.revealed[key] ?: masked, type = null, onClick = { onAction(SecureStorageUiAction.ToggleValue(key)) })
                }
            }
        }
    }
}

@Composable
private fun EntryRow(key: String, value: String, type: String?, onClick: (() -> Unit)?) {
    Column(
        Modifier.fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = PokeSpacing.lg, vertical = PokeSpacing.md),
    ) {
        Text(
            if (type != null) "$key  ($type)" else key,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(value, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
    }
    HorizontalDivider()
}
