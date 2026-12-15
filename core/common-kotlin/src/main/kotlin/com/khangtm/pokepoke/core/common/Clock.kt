package com.khangtm.pokepoke.core.common

/** Current time in epoch milliseconds, injected in place of `System.currentTimeMillis()` so tests do not depend on the real clock. */
fun interface Clock {
    fun nowMillis(): Long
}
