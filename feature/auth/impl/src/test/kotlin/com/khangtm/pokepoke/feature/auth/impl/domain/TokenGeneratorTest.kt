package com.khangtm.pokepoke.feature.auth.impl.domain

import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TokenGeneratorTest {

    private val generator = TokenGeneratorImpl()

    @Test
    fun `token is 32 bytes in URL-safe Base64 without padding`() {
        val token = generator.generate()

        assertFalse(token.contains('='))
        assertFalse(token.contains('+') || token.contains('/'))
        assertEquals(32, Base64.getUrlDecoder().decode(token).size)
    }

    @Test
    fun `every token is different`() {
        assertNotEquals(generator.generate(), generator.generate())
    }

    @Test
    fun `system clock returns the current time`() {
        val before = System.currentTimeMillis()

        assertTrue(SystemClock().nowMillis() >= before)
    }
}
