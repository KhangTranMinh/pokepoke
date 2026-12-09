package com.khangtm.pokepoke.feature.auth.impl.data

import javax.inject.Inject

/** Current time, injectable so tests do not depend on the real clock. */
internal fun interface Clock {
    fun nowMillis(): Long
}

internal class SystemClock @Inject constructor() : Clock {
    override fun nowMillis(): Long = System.currentTimeMillis()
}
