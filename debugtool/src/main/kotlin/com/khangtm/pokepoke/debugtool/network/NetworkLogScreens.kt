package com.khangtm.pokepoke.debugtool.network

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.khangtm.pokepoke.debugtool.DebugEmpty
import com.khangtm.pokepoke.debugtool.DebugScaffold
import com.khangtm.pokepoke.debugtool.R
import com.khangtm.pokepoke.ui.designsystem.PokeSearchField
import com.khangtm.pokepoke.ui.designsystem.PokeSpacing
import com.khangtm.pokepoke.ui.designsystem.PokeTextButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

@Composable
internal fun NetworkLogListScreen(
    state: NetworkLogUiState,
    onAction: (NetworkLogUiAction) -> Unit,
    onOpen: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DebugScaffold(
        title = stringResource(R.string.debugtool_home_network),
        onBack = onBack,
        modifier = modifier,
        actions = { PokeTextButton(stringResource(R.string.debugtool_clear), onClick = { onAction(NetworkLogUiAction.Clear) }) },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            PokeSearchField(
                query = state.filter,
                onQueryChange = { onAction(NetworkLogUiAction.FilterChanged(it)) },
                onSearch = {},
                onClear = { onAction(NetworkLogUiAction.FilterChanged("")) },
                placeholder = stringResource(R.string.debugtool_network_filter),
                modifier = Modifier.fillMaxWidth().padding(PokeSpacing.md),
            )
            val visible = state.visible
            if (visible.isEmpty()) {
                DebugEmpty()
            } else {
                LazyColumn {
                    items(visible, key = { it.id }) { entry ->
                        NetworkLogRow(entry, onClick = { onOpen(entry.id) })
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun NetworkLogRow(entry: NetworkLogEntry, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = PokeSpacing.lg, vertical = PokeSpacing.md),
        verticalArrangement = Arrangement.spacedBy(PokeSpacing.xs),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(PokeSpacing.sm)) {
            Text(entry.method, fontWeight = FontWeight.Bold)
            Text(
                entry.responseCode?.toString() ?: stringResource(R.string.debugtool_network_failed),
                color = entry.statusClass.color(),
                fontWeight = FontWeight.Bold,
            )
            Text(stringResource(R.string.debugtool_network_duration, entry.durationMs), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(formatTime(entry.timestampMs), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(entry.path, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
    }
}

@Composable
private fun StatusClass.color(): Color = when (this) {
    StatusClass.SUCCESS -> Color(0xFF2E7D32)
    StatusClass.CLIENT_ERROR -> Color(0xFFEF6C00)
    StatusClass.SERVER_ERROR, StatusClass.ERROR -> MaterialTheme.colorScheme.error
    StatusClass.OTHER -> MaterialTheme.colorScheme.onSurface
}

@Composable
internal fun NetworkLogDetailScreen(
    entry: NetworkLogEntry?,
    onCopy: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    DebugScaffold(
        title = entry?.let { "${it.method} ${it.path}" } ?: stringResource(R.string.debugtool_home_network),
        onBack = onBack,
        modifier = modifier,
        actions = {
            if (entry != null) {
                PokeTextButton(stringResource(R.string.debugtool_copy), onClick = { onCopy(entry.detailText(tab == 0)) })
            }
        },
    ) { padding ->
        if (entry == null) {
            Column(Modifier.padding(padding)) { Text(stringResource(R.string.debugtool_network_not_found), Modifier.padding(PokeSpacing.lg)) }
        } else {
            Column(Modifier.padding(padding)) {
                PrimaryTabRow(selectedTabIndex = tab) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.debugtool_network_request)) })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.debugtool_network_response)) })
                }
                SelectionContainer(Modifier.verticalScroll(rememberScrollState())) {
                    Column(Modifier.fillMaxWidth().padding(PokeSpacing.lg), verticalArrangement = Arrangement.spacedBy(PokeSpacing.sm)) {
                        val isRequest = tab == 0
                        Text(entry.url, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                        entry.error?.takeIf { !isRequest }?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        Text(stringResource(R.string.debugtool_network_headers), fontWeight = FontWeight.Bold)
                        Text(entry.headersText(isRequest), fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                        Text(stringResource(R.string.debugtool_network_body), fontWeight = FontWeight.Bold)
                        Text(
                            entry.body(isRequest)?.prettyJson() ?: stringResource(R.string.debugtool_network_no_body),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
    }
}

internal fun NetworkLogEntry.headersText(request: Boolean): String =
    (if (request) requestHeaders else responseHeaders).joinToString("\n") { (name, value) -> "$name: $value" }

internal fun NetworkLogEntry.body(request: Boolean): String? = if (request) requestBody else responseBody

/** The text the Copy button puts on the clipboard: URL, headers and body of the tab being shown. */
internal fun NetworkLogEntry.detailText(request: Boolean): String =
    listOf("$method $url", headersText(request), body(request)?.prettyJson().orEmpty()).filter { it.isNotEmpty() }.joinToString("\n\n")

/** Indents JSON; any other text (or invalid JSON) is returned as it is. */
internal fun String.prettyJson(): String {
    val trimmed = trim()
    return try {
        when {
            trimmed.startsWith("{") -> JSONObject(trimmed).toString(2)
            trimmed.startsWith("[") -> JSONArray(trimmed).toString(2)
            else -> this
        }
    } catch (_: org.json.JSONException) {
        this
    }
}

internal fun formatTime(timestampMs: Long): String =
    SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(timestampMs))
