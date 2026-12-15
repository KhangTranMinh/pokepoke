package com.khangtm.pokepoke.feature.heartbeat.impl.trigger

import android.content.ComponentCallbacks
import android.content.Context
import android.content.res.Configuration
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.khangtm.pokepoke.feature.auth.api.AuthState
import com.khangtm.pokepoke.feature.auth.api.ObserveAuthStateUseCase
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.feature.heartbeat.api.HeartbeatStarter
import com.khangtm.pokepoke.feature.heartbeat.impl.domain.SendHeartbeatUseCase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * Turns the events that can make a heartbeat due into one stream and calls [sendHeartbeat] for it, on the application
 * scope and [ioDispatcher]; the UI never waits for it. The use case decides whether anything is sent, so a trigger that
 * changed nothing costs a few reads.
 *
 * Triggers: the process comes to the foreground (`ON_START`) or resumes (`ON_RESUME`: also after the system permission
 * dialog or the notification settings), the app configuration changes (a new language on Android 13+), and the signed-in
 * user changes (login / logout). Triggers within [DEBOUNCE_MILLIS] collapse into one, and they are handled one at a time.
 */
internal class HeartbeatStarterImpl(
    private val context: Context,
    private val lifecycle: Lifecycle,
    private val observeAuthState: ObserveAuthStateUseCase,
    private val sendHeartbeat: SendHeartbeatUseCase,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
) : HeartbeatStarter {

    private val lifecycleTriggers = Channel<Unit>(Channel.CONFLATED)

    @OptIn(FlowPreview::class)
    override fun start() {
        lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_START || event == Lifecycle.Event.ON_RESUME) lifecycleTriggers.trySend(Unit)
            },
        )
        context.registerComponentCallbacks(
            object : ComponentCallbacks {
                override fun onConfigurationChanged(newConfig: Configuration) {
                    lifecycleTriggers.trySend(Unit)
                }

                @Deprecated("Deprecated in Java")
                override fun onLowMemory() = Unit
            },
        )
        val authChanges = observeAuthState()
            .map { ((it as? AppResult.Success)?.value as? AuthState.LoggedIn)?.session?.userId }
            .distinctUntilChanged()
            .map { }
        scope.launch(ioDispatcher) {
            merge(lifecycleTriggers.receiveAsFlow(), authChanges)
                .debounce(DEBOUNCE_MILLIS)
                .collect { sendHeartbeat() }
        }
    }

    internal companion object {
        const val DEBOUNCE_MILLIS = 500L
    }
}
