package com.khangtm.pokepoke.debugtool

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CrashTestTest {

    @Test
    fun `test crash throws a RuntimeException with the fixed message`() {
        val error = assertThrows(RuntimeException::class.java) { throwTestCrash() }

        assertEquals(TEST_CRASH_MESSAGE, error.message)
    }
}
