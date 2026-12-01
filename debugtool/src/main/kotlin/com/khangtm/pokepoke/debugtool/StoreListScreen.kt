package com.khangtm.pokepoke.debugtool

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.khangtm.pokepoke.ui.designsystem.PokeListItem

/** A plain list of names (databases, tables, key-value stores); `supporting` is the optional second line of a name. */
@Composable
internal fun NameListScreen(
    title: String,
    names: DebugLoad<List<String>>,
    onOpen: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: (String) -> String? = { null },
) {
    DebugScaffold(title, onBack = onBack, modifier = modifier) { padding ->
        DebugLoadContent(names, Modifier.padding(padding)) { list ->
            if (list.isEmpty()) {
                DebugEmpty(Modifier.padding(padding))
            } else {
                LazyColumn(Modifier.padding(padding)) {
                    items(list) { name ->
                        PokeListItem(headline = name, supporting = supporting(name), onClick = { onOpen(name) })
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}
