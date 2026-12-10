package com.khangtm.pokepoke.debugtool

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.khangtm.pokepoke.debugtool.database.DatabaseUiAction
import com.khangtm.pokepoke.debugtool.database.DatabaseViewModel
import com.khangtm.pokepoke.debugtool.database.TableListScreen
import com.khangtm.pokepoke.debugtool.database.TableRowsScreen
import com.khangtm.pokepoke.debugtool.deeplink.DeeplinkScreen
import com.khangtm.pokepoke.debugtool.deeplink.DeeplinkUiAction
import com.khangtm.pokepoke.debugtool.deeplink.DeeplinkViewModel
import com.khangtm.pokepoke.debugtool.network.NetworkLogDetailScreen
import com.khangtm.pokepoke.debugtool.network.NetworkLogListScreen
import com.khangtm.pokepoke.debugtool.network.NetworkLogViewModel
import com.khangtm.pokepoke.debugtool.storage.SecureEntriesScreen
import com.khangtm.pokepoke.debugtool.storage.SecureStorageUiAction
import com.khangtm.pokepoke.debugtool.storage.SecureStorageViewModel
import com.khangtm.pokepoke.debugtool.storage.StorageEntriesScreen
import com.khangtm.pokepoke.debugtool.storage.StorageUiAction
import com.khangtm.pokepoke.debugtool.storage.StorageViewModel
import kotlinx.coroutines.launch

/** Root of the debug tool: its own back stack, no `Navigator` of the app. */
@Composable
internal fun DebugToolRoute(onFinish: () -> Unit) {
    val backStack = remember { mutableStateListOf<DebugScreen>(DebugScreen.Home) }
    BackHandler(enabled = backStack.size > 1) { backStack.removeAt(backStack.lastIndex) }
    val push: (DebugScreen) -> Unit = { backStack.add(it) }
    val back: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) else onFinish() }

    when (val screen = backStack.last()) {
        DebugScreen.Home -> {
            val home: DebugHomeViewModel = hiltViewModel()
            DebugHomeScreen(home.version.name, home.version.code, onOpen = push, onCrashTest = ::throwTestCrash, onBack = onFinish)
        }
        DebugScreen.NetworkLogList -> {
            val viewModel: NetworkLogViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            NetworkLogListScreen(state, viewModel::onAction, onOpen = { push(DebugScreen.NetworkLogDetail(it)) }, onBack = back)
        }
        is DebugScreen.NetworkLogDetail -> {
            val viewModel: NetworkLogViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val clipboard = LocalClipboard.current
            val scope = rememberCoroutineScope()
            NetworkLogDetailScreen(
                entry = state.entry(screen.id),
                onCopy = { text -> scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("network", text))) } },
                onBack = back,
            )
        }
        DebugScreen.DatabaseList -> {
            val viewModel: DatabaseViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) { viewModel.onAction(DatabaseUiAction.LoadDatabases) }
            NameListScreen(
                title = stringResource(R.string.debugtool_home_database),
                names = state.databases,
                onOpen = { push(DebugScreen.TableList(it)) },
                onBack = back,
            )
        }
        is DebugScreen.TableList -> {
            val viewModel: DatabaseViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(screen.database) { viewModel.onAction(DatabaseUiAction.OpenDatabase(screen.database)) }
            TableListScreen(screen.database, state.tables, onOpen = { push(DebugScreen.TableRows(screen.database, it)) }, onBack = back)
        }
        is DebugScreen.TableRows -> {
            val viewModel: DatabaseViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(screen) { viewModel.onAction(DatabaseUiAction.OpenTable(screen.database, screen.table)) }
            TableRowsScreen(screen.table, state, viewModel::onAction, onBack = back)
        }
        DebugScreen.StorageList -> {
            val viewModel: StorageViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) { viewModel.onAction(StorageUiAction.LoadStores) }
            NameListScreen(
                title = stringResource(R.string.debugtool_home_storage),
                names = DebugLoad.Loaded(state.stores),
                onOpen = { push(DebugScreen.StorageEntries(it)) },
                onBack = back,
            )
        }
        is DebugScreen.StorageEntries -> {
            val viewModel: StorageViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(screen.store) { viewModel.onAction(StorageUiAction.OpenStore(screen.store)) }
            StorageEntriesScreen(screen.store, state.entries, onBack = back)
        }
        DebugScreen.SecureStorageList -> {
            val viewModel: SecureStorageViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) { viewModel.onAction(SecureStorageUiAction.LoadStores) }
            NameListScreen(
                title = stringResource(R.string.debugtool_home_secure_storage),
                names = DebugLoad.Loaded(state.stores),
                onOpen = { push(DebugScreen.SecureEntries(it)) },
                onBack = back,
            )
        }
        is DebugScreen.SecureEntries -> {
            val viewModel: SecureStorageViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(screen.store) { viewModel.onAction(SecureStorageUiAction.OpenStore(screen.store)) }
            SecureEntriesScreen(screen.store, state, viewModel::onAction, onBack = back)
        }
        DebugScreen.DeeplinkTester -> DeeplinkTesterRoute(back)
    }
}

@Composable
private fun DeeplinkTesterRoute(onBack: () -> Unit) {
    val viewModel: DeeplinkViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.onAction(if (granted) DeeplinkUiAction.SendNotification else DeeplinkUiAction.NotificationPermissionDenied)
    }
    DeeplinkScreen(
        state = state,
        onAction = viewModel::onAction,
        onOpen = { uri ->
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri.toUri()).setPackage(context.packageName))
            } catch (_: ActivityNotFoundException) {
                // No activity of this build handles the link: that is a result of the test, nothing to report.
            }
        },
        onSendNotification = {
            if (viewModel.canNotify()) {
                viewModel.onAction(DeeplinkUiAction.SendNotification)
            } else {
                permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onBack = onBack,
    )
}
