package com.khangtm.pokepoke.debugtool

internal const val TEST_CRASH_MESSAGE = "Crash test from the debug tool"

/**
 * Throws on purpose to check by hand that a crash reaches the crash dashboard (docs/design/screens.md §8). Plain
 * exception: the debug tool does not know which crash backend the app uses.
 */
internal fun throwTestCrash() {
    throw RuntimeException(TEST_CRASH_MESSAGE)
}
