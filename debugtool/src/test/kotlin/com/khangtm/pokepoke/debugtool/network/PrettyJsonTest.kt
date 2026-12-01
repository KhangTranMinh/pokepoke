package com.khangtm.pokepoke.debugtool.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PrettyJsonTest {

    @Test
    fun `indents objects and arrays`() {
        assertEquals("{\n  \"a\": 1\n}", """{"a":1}""".prettyJson())
        assertEquals("[\n  1,\n  2\n]", "[1,2]".prettyJson())
    }

    @Test
    fun `leaves other text and invalid json as it is`() {
        assertEquals("plain", "plain".prettyJson())
        assertEquals("{oops", "{oops".prettyJson())
    }

    @Test
    fun `detail text holds url headers and body of the chosen tab`() {
        val text = entry(1).detailText(request = false)

        assertTrue(text.startsWith("GET https://example.com/pokemon/1"))
        assertTrue("Content-Type: application/json" in text)
        assertTrue("\"name\": \"pikachu\"" in text)
        assertTrue("Accept" !in text)
    }

    @Test
    fun `time is formatted as hours minutes seconds`() {
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("UTC"))

        assertEquals("03:04:00", formatTime(1_767_323_040_000L))
    }
}
