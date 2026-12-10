package com.khangtm.pokepoke.crash

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.khangtm.pokepoke.core.common.CrashReporter

/** Collection is on only when the flavor flag `CRASHLYTICS_ENABLED` is true AND the build is not a debug build. */
internal fun crashCollectionEnabled(flavorFlag: Boolean, isDebugBuild: Boolean): Boolean = flavorFlag && !isDebugBuild

/** [CrashReporter] that does nothing: debug builds and flavors with the flag off (`dev`). */
internal object NoOpCrashReporter : CrashReporter {
    override fun setKey(key: String, value: String) = Unit
    override fun log(message: String) = Unit
    override fun recordNonFatal(throwable: Throwable) = Unit
}

/**
 * Crashlytics-backed [CrashReporter]. The manifest keeps collection off (`firebase_crashlytics_collection_enabled`);
 * creating this class turns it on, so only a build that chose it ever sends. Does nothing when Firebase is not
 * initialized (Robolectric does not run `FirebaseInitProvider`), so tests never reach Firebase.
 */
internal class FirebaseCrashReporter(context: Context) : CrashReporter {
    private val crashlytics: FirebaseCrashlytics? =
        if (FirebaseApp.getApps(context).isEmpty()) null
        else FirebaseCrashlytics.getInstance().also { it.isCrashlyticsCollectionEnabled = true }

    override fun setKey(key: String, value: String) {
        crashlytics?.setCustomKey(key, value)
    }

    override fun log(message: String) {
        crashlytics?.log(message)
    }

    override fun recordNonFatal(throwable: Throwable) {
        crashlytics?.recordException(throwable)
    }
}

/** Keys on every report: where the build came from and which language the user sees. No personal data. */
internal fun CrashReporter.setAppKeys(flavor: String, versionName: String, versionCode: Long, language: String) {
    setKey(KEY_FLAVOR, flavor)
    setKey(KEY_VERSION_NAME, versionName)
    setKey(KEY_VERSION_CODE, versionCode.toString())
    setKey(KEY_LANGUAGE, language)
}

internal const val KEY_FLAVOR = "flavor"
internal const val KEY_VERSION_NAME = "versionName"
internal const val KEY_VERSION_CODE = "versionCode"
internal const val KEY_LANGUAGE = "language"
