package com.khangtm.pokepoke.crash

import androidx.compose.runtime.snapshots.Snapshot
import androidx.navigation3.runtime.NavKey
import androidx.test.core.app.ApplicationProvider
import com.khangtm.pokepoke.core.common.FakeCrashReporter
import com.khangtm.pokepoke.core.navigation.FakeNavigator
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.di.CrashModule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private data class ScreenAKey(val id: Int = 7) : NavKey
private data object ScreenBKey : NavKey

@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class CrashReportersTest {

    @Test
    fun `collection is on only for a release build of a flavor with the flag on`() {
        assertTrue(crashCollectionEnabled(flavorFlag = true, isDebugBuild = false))
        assertFalse(crashCollectionEnabled(flavorFlag = true, isDebugBuild = true))
        assertFalse(crashCollectionEnabled(flavorFlag = false, isDebugBuild = false))
        assertFalse(crashCollectionEnabled(flavorFlag = false, isDebugBuild = true))
    }

    @Test
    fun `debug build or flag off provides the no-op reporter`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()

        assertSame(NoOpCrashReporter, CrashModule.provideCrashReporter(context, flavorFlag = true, isDebugBuild = true))
        assertSame(NoOpCrashReporter, CrashModule.provideCrashReporter(context, flavorFlag = false, isDebugBuild = false))
    }

    @Test
    fun `firebase reporter does nothing when Firebase is not initialized`() {
        val reporter = FirebaseCrashReporter(ApplicationProvider.getApplicationContext())

        reporter.setKey("k", "v")
        reporter.log("m")
        reporter.recordNonFatal(RuntimeException())
    }

    @Test
    fun `app keys are flavor, version name, version code and language`() {
        val reporter = FakeCrashReporter()

        reporter.setAppKeys(flavor = "qa", versionName = "1.4.0-qa", versionCode = 401, language = "vi")

        assertEquals(
            mapOf("flavor" to "qa", "versionName" to "1.4.0-qa", "versionCode" to "401", "language" to "vi"),
            reporter.keys,
        )
    }

    @Test
    fun `breadcrumb logs the top key name once per change and never its arguments`() = runTest(UnconfinedTestDispatcher()) {
        val scope = this
        val navigator = FakeNavigator(listOf(ScreenAKey()))
        val reporter = FakeCrashReporter()
        val job = scope.launch { logBackStackBreadcrumbs(navigator, reporter) }

        assertEquals(listOf("screen: ScreenAKey"), reporter.logs)

        navigator.execute(NavRequest.Push(ScreenBKey))
        Snapshot.sendApplyNotifications()
        kotlinx.coroutines.yield()
        assertEquals(listOf("screen: ScreenAKey", "screen: ScreenBKey"), reporter.logs)

        navigator.goBack()
        Snapshot.sendApplyNotifications()
        kotlinx.coroutines.yield()
        assertEquals(listOf("screen: ScreenAKey", "screen: ScreenBKey", "screen: ScreenAKey"), reporter.logs)
        job.cancel()
    }
}
