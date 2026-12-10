package com.khangtm.pokepoke.core.common

/**
 * Sends crash context to a crash-reporting backend. Generic: no module except the one that provides the implementation
 * (`:app`) knows which backend it is. Never pass personal data (username, token, request content).
 */
interface CrashReporter {
    /** Attaches [key] = [value] to every later crash report (a second call with the same [key] replaces the value). */
    fun setKey(key: String, value: String)

    /** Adds [message] to the breadcrumb log shown with the next crash report. */
    fun log(message: String)

    /** Sends a handled [throwable] as a non-fatal report. Not used by the app yet. */
    fun recordNonFatal(throwable: Throwable)
}
