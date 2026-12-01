package com.khangtm.pokepoke.debugtool.overlay

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.findViewTreeViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.findViewTreeSavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.khangtm.pokepoke.core.storage.api.KeyValueStore
import com.khangtm.pokepoke.debugtool.app.DebugToolActivity
import com.khangtm.pokepoke.ui.designsystem.PokeTheme

/** Adds the draggable bug button to every [ComponentActivity] except [DebugToolActivity]. */
internal class DebugOverlayInstaller(
    private val application: Application,
    private val positionStore: () -> KeyValueStore,
) : Application.ActivityLifecycleCallbacks {

    fun register() = application.registerActivityLifecycleCallbacks(this)

    override fun onActivityPostCreated(activity: Activity, savedInstanceState: Bundle?) {
        if (activity is ComponentActivity && activity !is DebugToolActivity) attach(activity)
    }

    /** Returns the added view, or null when the activity has no content container yet. */
    fun attach(activity: ComponentActivity): ComposeView? {
        val content = activity.findViewById<ViewGroup?>(android.R.id.content) ?: return null
        val view = ComposeView(activity)
        view.setContent {
            PokeTheme {
                DebugFab(
                    positionStore = positionStore(),
                    onOpen = { activity.startActivity(Intent(activity, DebugToolActivity::class.java)) },
                    onHide = { content.removeView(view) },
                )
            }
        }
        content.addView(view, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        if (view.findViewTreeLifecycleOwner() == null) view.setViewTreeLifecycleOwner(activity)
        if (view.findViewTreeViewModelStoreOwner() == null) view.setViewTreeViewModelStoreOwner(activity)
        if (view.findViewTreeSavedStateRegistryOwner() == null) view.setViewTreeSavedStateRegistryOwner(activity)
        return view
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
