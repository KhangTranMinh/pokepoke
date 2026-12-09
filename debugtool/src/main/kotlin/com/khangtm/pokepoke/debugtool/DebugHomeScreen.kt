package com.khangtm.pokepoke.debugtool

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.khangtm.pokepoke.ui.designsystem.PokeIcons
import com.khangtm.pokepoke.ui.designsystem.PokeListItem
import com.khangtm.pokepoke.ui.designsystem.PokeSpacing

@Composable
internal fun DebugHomeScreen(
    versionName: String,
    versionCode: Long,
    onOpen: (DebugScreen) -> Unit,
    onCrashTest: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DebugScaffold(stringResource(R.string.debugtool_title), onBack = onBack, modifier = modifier) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState())) {
            HomeEntry(R.string.debugtool_home_network, PokeIcons.Info) { onOpen(DebugScreen.NetworkLogList) }
            HomeEntry(R.string.debugtool_home_database, PokeIcons.Info) { onOpen(DebugScreen.DatabaseList) }
            HomeEntry(R.string.debugtool_home_storage, PokeIcons.Info) { onOpen(DebugScreen.StorageList) }
            HomeEntry(R.string.debugtool_home_secure_storage, PokeIcons.Lock) { onOpen(DebugScreen.SecureStorageList) }
            HomeEntry(R.string.debugtool_home_deeplink, PokeIcons.Forward) { onOpen(DebugScreen.DeeplinkTester) }
            HomeEntry(R.string.debugtool_home_crash_test, PokeIcons.Info, onCrashTest)
            Text(
                stringResource(R.string.debugtool_app_version, versionName, versionCode),
                modifier = Modifier.padding(PokeSpacing.lg),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HomeEntry(title: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    PokeListItem(headline = stringResource(title), leadingIcon = icon, onClick = onClick)
    HorizontalDivider()
}
