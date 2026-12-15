package com.khangtm.pokepoke.feature.heartbeat.api

/**
 * What the device reports in a heartbeat (backend `docs/api.md` §11.1), read on every send. [locale] is the language the
 * app is shown in (`en` / `vi`), [pushEnabled] whether notifications are allowed right now.
 */
data class HeartbeatDeviceInfo(
    val flavor: String,
    val appVersion: String,
    val buildNumber: Long,
    val osVersion: String,
    val deviceModel: String,
    val locale: String,
    val pushEnabled: Boolean,
)

/** Provided by `:app` (it knows `BuildConfig`, `Build`, the app language and the notification setting). */
fun interface HeartbeatDeviceInfoProvider {
    fun read(): HeartbeatDeviceInfo
}

/**
 * Starts reporting: `:app` calls it once in `Application.onCreate()` (main thread). Sends when the app comes to the
 * foreground, and at once when the user signs in / out, the language or the notification permission changes.
 */
fun interface HeartbeatStarter {
    fun start()
}
