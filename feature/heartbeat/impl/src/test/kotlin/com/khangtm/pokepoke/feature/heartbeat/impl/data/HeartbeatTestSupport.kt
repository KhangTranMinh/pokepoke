package com.khangtm.pokepoke.feature.heartbeat.impl.data

import com.khangtm.pokepoke.feature.heartbeat.api.HeartbeatDeviceInfo

internal fun deviceInfo(
    locale: String = "vi",
    pushEnabled: Boolean = true,
): HeartbeatDeviceInfo = HeartbeatDeviceInfo(
    flavor = "dev",
    appVersion = "1.5.0",
    buildNumber = 501,
    osVersion = "16",
    deviceModel = "Pixel 9",
    locale = locale,
    pushEnabled = pushEnabled,
)
