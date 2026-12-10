package com.khangtm.pokepoke.core.common

import org.junit.Assert.assertEquals
import org.junit.Test

class CrashReporterTest {

    @Test
    fun `fake keeps the last value of a key and the order of logs`() {
        val reporter = FakeCrashReporter()

        reporter.setKey("flavor", "qa")
        reporter.setKey("flavor", "stg")
        reporter.log("a")
        reporter.log("b")

        assertEquals(mapOf("flavor" to "stg"), reporter.keys)
        assertEquals(listOf("a", "b"), reporter.logs)
    }

    @Test
    fun `fake records non fatal throwables`() {
        val reporter = FakeCrashReporter()
        val error = IllegalStateException("x")

        reporter.recordNonFatal(error)

        assertEquals(listOf<Throwable>(error), reporter.nonFatals)
    }
}
