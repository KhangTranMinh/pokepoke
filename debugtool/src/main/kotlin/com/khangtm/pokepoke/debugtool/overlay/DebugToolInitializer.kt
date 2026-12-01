package com.khangtm.pokepoke.debugtool.overlay

import android.app.Application
import android.content.Context
import androidx.startup.Initializer
import com.khangtm.pokepoke.debugtool.di.DebugToolEntryPoint
import dagger.hilt.android.EntryPointAccessors

/** Runs at app start (androidx.startup, declared in this module's manifest) and registers the bug button on every activity. */
class DebugToolInitializer : Initializer<Unit> {

    override fun create(context: Context) {
        val application = context.applicationContext as Application
        DebugOverlayInstaller(application) {
            EntryPointAccessors.fromApplication(application, DebugToolEntryPoint::class.java)
                .keyValueStoreFactory()
                .create(POSITION_STORE)
        }.register()
    }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()

    companion object {
        /** Name of the key-value store that keeps the button position. */
        const val POSITION_STORE = "debugtool"
    }
}
