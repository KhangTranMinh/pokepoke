package com.khangtm.pokepoke.feature.heartbeat.impl.trigger

import android.app.Application
import android.content.res.Configuration
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.test.core.app.ApplicationProvider
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.feature.auth.api.AuthState
import com.khangtm.pokepoke.feature.auth.api.FakeAuthSession
import com.khangtm.pokepoke.feature.auth.api.Session
import com.khangtm.pokepoke.feature.heartbeat.impl.domain.SendHeartbeatUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class HeartbeatStarterImplTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val dispatcher = StandardTestDispatcher()
    private val scope = TestScope(dispatcher)
    private val auth = FakeAuthSession()
    private var calls = 0
    private val owner = object : LifecycleOwner {
        val registry = LifecycleRegistry.createUnsafe(this)
        override val lifecycle: Lifecycle get() = registry
    }

    private fun start() {
        HeartbeatStarterImpl(
            context, owner.lifecycle, auth.observeAuthState, SendHeartbeatUseCase { calls++; AppResult.Success(Unit) }, scope, dispatcher,
        ).start()
        scope.advanceUntilIdle() // the initial auth state triggers once
        calls = 0
    }

    private fun settle() = scope.advanceTimeBy(HeartbeatStarterImpl.DEBOUNCE_MILLIS + 1).also { scope.runCurrent() }

    @Test
    fun `sends once when the app starts`() {
        scope.runCurrent()
        HeartbeatStarterImpl(
            context, owner.lifecycle, auth.observeAuthState, SendHeartbeatUseCase { calls++; AppResult.Success(Unit) }, scope, dispatcher,
        ).start()

        scope.advanceUntilIdle()

        assertEquals(1, calls)
    }

    @Test
    fun `foreground sends`() {
        start()

        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        settle()

        assertEquals(1, calls)
    }

    @Test
    fun `start and resume together send once`() {
        start()

        owner.registry.currentState = Lifecycle.State.RESUMED
        settle()

        assertEquals(1, calls)
    }

    @Test
    fun `coming back to resumed (permission dialog closed) sends`() {
        start()
        owner.registry.currentState = Lifecycle.State.RESUMED
        settle()
        calls = 0

        owner.registry.currentState = Lifecycle.State.STARTED
        owner.registry.currentState = Lifecycle.State.RESUMED
        settle()

        assertEquals(1, calls)
    }

    @Test
    fun `configuration change sends`() {
        start()

        context.onConfigurationChanged(Configuration())
        settle()

        assertEquals(1, calls)
    }

    @Test
    fun `login and logout send, an unchanged state does not`() {
        start()

        auth.state.value = AppResult.Success(AuthState.LoggedIn(Session("u1", "a@b.c", "Ash", 1L)))
        settle()
        assertEquals(1, calls)

        // Same user again (e.g. a refreshed display name): nothing new.
        auth.state.value = AppResult.Success(AuthState.LoggedIn(Session("u1", "a@b.c", "Ash 2", 2L)))
        settle()
        assertEquals(1, calls)

        auth.state.value = AppResult.Success(AuthState.LoggedOut)
        settle()
        assertEquals(2, calls)
    }

    @Test
    fun `no trigger sends nothing`() {
        start()

        scope.advanceUntilIdle()

        assertEquals(0, calls)
    }
}
