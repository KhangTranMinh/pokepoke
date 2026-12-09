package com.khangtm.pokepoke.business.data.network

import org.junit.Assert.assertEquals
import org.junit.Test

class BackendErrorCodeParserTest {

    private val parser = BackendErrorCodeParser()

    @Test
    fun `backend error body gives its code`() {
        val body = """{"error":{"code":"rate_limited","message":"Too many requests","requestId":"7f3a","attemptsLeft":3}}"""
        assertEquals("rate_limited", parser.parse(body))
    }

    @Test
    fun `body without a code gives null`() {
        assertEquals(null, parser.parse("""{"error":{"message":"x"}}"""))
        assertEquals(null, parser.parse("""{"error":{"code":""}}"""))
        assertEquals(null, parser.parse("""{"error":null}"""))
        assertEquals(null, parser.parse("""{"status":"oops"}"""))
    }

    @Test
    fun `empty or non JSON body gives null`() {
        assertEquals(null, parser.parse(""))
        assertEquals(null, parser.parse("<html>Bad gateway</html>"))
        assertEquals(null, parser.parse("""{"error":"""))
        assertEquals(null, parser.parse("[1,2]"))
        assertEquals(null, parser.parse("""{"error":{"code":42}}"""))
    }
}
