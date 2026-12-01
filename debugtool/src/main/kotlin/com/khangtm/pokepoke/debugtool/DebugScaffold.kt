package com.khangtm.pokepoke.debugtool

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.khangtm.pokepoke.ui.designsystem.PokeSpacing
import com.khangtm.pokepoke.ui.designsystem.PokeTopAppBar

/** Top bar + content shared by every debug screen. */
@Composable
internal fun DebugScaffold(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            PokeTopAppBar(
                title = title,
                onBack = onBack,
                navigationContentDescription = stringResource(R.string.debugtool_back),
                actions = actions,
            )
        },
        content = content,
    )
}

/** Shows [load] as a spinner, a message or [content]. */
@Composable
internal fun <T> DebugLoadContent(
    load: DebugLoad<T>,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    when (load) {
        DebugLoad.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is DebugLoad.Failed -> Box(modifier.fillMaxSize().padding(PokeSpacing.lg), contentAlignment = Alignment.Center) {
            Text(load.message, color = MaterialTheme.colorScheme.error)
        }
        is DebugLoad.Loaded -> content(load.value)
    }
}

@Composable
internal fun DebugEmpty(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.debugtool_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
