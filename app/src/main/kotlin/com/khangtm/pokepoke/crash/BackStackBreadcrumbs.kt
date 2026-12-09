package com.khangtm.pokepoke.crash

import androidx.compose.runtime.snapshotFlow
import com.khangtm.pokepoke.core.common.CrashReporter
import com.khangtm.pokepoke.core.navigation.Navigator
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Logs the class name of the top `NavKey` (never its arguments, which may carry ids) every time it changes, so a crash
 * report shows the screens the user went through. Runs until the caller's scope is cancelled.
 */
internal suspend fun logBackStackBreadcrumbs(navigator: Navigator, crashReporter: CrashReporter) {
    snapshotFlow { navigator.backStack.lastOrNull()?.let { it::class.simpleName } }
        .distinctUntilChanged()
        .collect { name -> if (name != null) crashReporter.log("screen: $name") }
}
