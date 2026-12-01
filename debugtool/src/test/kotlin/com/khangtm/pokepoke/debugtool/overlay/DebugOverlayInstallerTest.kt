package com.khangtm.pokepoke.debugtool.overlay

import android.app.Application
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.ComposeView
import androidx.test.core.app.ApplicationProvider
import com.khangtm.pokepoke.core.storage.api.FakeKeyValueStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DebugOverlayInstallerTest {

    private val installer = DebugOverlayInstaller(ApplicationProvider.getApplicationContext<Application>()) { FakeKeyValueStore("debugtool") }

    private fun ViewGroup.composeViews() = (0 until childCount).map(::getChildAt).filterIsInstance<ComposeView>()

    @Test
    fun `adds the bug button over the content of an activity`() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).create().get()

        val view = installer.attach(activity)

        assertNotNull(view)
        assertEquals(listOf(view), activity.findViewById<ViewGroup>(android.R.id.content).composeViews())
    }

    @Test
    fun `post create callback attaches to a component activity`() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).create().get()

        installer.onActivityPostCreated(activity, null)

        assertEquals(1, activity.findViewById<ViewGroup>(android.R.id.content).composeViews().size)
    }

    @Test
    fun `other activities are left alone`() {
        val activity = Robolectric.buildActivity(android.app.Activity::class.java).create().get()

        installer.onActivityPostCreated(activity, null)

        assertEquals(0, activity.findViewById<ViewGroup>(android.R.id.content).composeViews().size)
    }
}
