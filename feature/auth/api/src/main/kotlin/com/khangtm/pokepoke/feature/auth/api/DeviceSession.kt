package com.khangtm.pokepoke.feature.auth.api

/** One signed-in device of the account (backend `GET v1/me/sessions`). Times are epoch milliseconds. */
data class DeviceSession(
    val id: String,
    val deviceName: String,
    val createdAtEpochMillis: Long,
    val lastUsedAtEpochMillis: Long,
    /** The session of this device: it has no "Sign out" button (that is the normal logout). */
    val isCurrent: Boolean,
)
