package com.khangtm.pokepoke.core.common

/** [CrashReporter] for tests: records everything it receives and never sends anything. */
class FakeCrashReporter : CrashReporter {
    private val keyMap = linkedMapOf<String, String>()
    private val logList = mutableListOf<String>()
    private val nonFatalList = mutableListOf<Throwable>()

    /** Current custom keys (the last value of each key). */
    val keys: Map<String, String> get() = keyMap

    /** Breadcrumb messages in call order. */
    val logs: List<String> get() = logList

    /** Throwables passed to [recordNonFatal] in call order. */
    val nonFatals: List<Throwable> get() = nonFatalList

    override fun setKey(key: String, value: String) {
        keyMap[key] = value
    }

    override fun log(message: String) {
        logList += message
    }

    override fun recordNonFatal(throwable: Throwable) {
        nonFatalList += throwable
    }
}
