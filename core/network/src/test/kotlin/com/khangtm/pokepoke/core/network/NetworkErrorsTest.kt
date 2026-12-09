package com.khangtm.pokepoke.core.network

import com.khangtm.pokepoke.core.common.DataError
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class NetworkErrorsTest {

    private fun http(code: Int, body: String = "") = HttpException(Response.error<Any>(code, body.toResponseBody(null)))

    /** Test parser of `code=<value>` bodies. */
    private val parser = HttpErrorCodeParser { body -> body.substringAfter("code=", "").ifEmpty { null } }

    @Test
    fun `SocketTimeoutException is Timeout`() {
        assertEquals(DataError.Network.Timeout, SocketTimeoutException("slow").toNetworkDataError())
    }

    @Test
    fun `other IOException is NoConnection`() {
        assertEquals(DataError.Network.NoConnection, IOException("io").toNetworkDataError())
        assertEquals(DataError.Network.NoConnection, UnknownHostException("host").toNetworkDataError())
        assertEquals(DataError.Network.NoConnection, ConnectException("refused").toNetworkDataError())
    }

    @Test
    fun `HTTP 404 is NotFound`() {
        assertEquals(DataError.NotFound, http(404).toNetworkDataError())
    }

    @Test
    fun `other HTTP codes carry the code`() {
        assertEquals(DataError.Network.Http(500), http(500).toNetworkDataError())
        assertEquals(DataError.Network.Http(401), http(401).toNetworkDataError())
        assertEquals(DataError.Network.Http(429), http(429).toNetworkDataError())
    }

    @Test
    fun `HTTP error body is read through the parser`() {
        assertEquals(DataError.Network.Http(429, "rate_limited"), http(429, "code=rate_limited").toNetworkDataError(parser))
        assertEquals(DataError.Network.Http(502, "upstream_unavailable"), http(502, "code=upstream_unavailable").toNetworkDataError(parser))
    }

    @Test
    fun `no code when the body is empty or the parser finds none`() {
        assertEquals(DataError.Network.Http(500), http(500).toNetworkDataError(parser))
        assertEquals(DataError.Network.Http(500), http(500, "nothing here").toNetworkDataError(parser))
        assertEquals(DataError.Network.Http(429), http(429, "code=rate_limited").toNetworkDataError())
    }

    @Test
    fun `a parser that throws gives no code`() {
        val failing = HttpErrorCodeParser { error("boom") }
        assertEquals(DataError.Network.Http(500), http(500, "code=x").toNetworkDataError(failing))
    }

    @Test
    fun `only the first 16 KB of the body is given to the parser`() {
        var length = -1
        val measuring = HttpErrorCodeParser { body -> length = body.length; null }
        http(500, "a".repeat(100_000)).toNetworkDataError(measuring)
        assertEquals(16 * 1024, length)
    }

    @Test
    fun `HTTP 404 is NotFound even when the body has a code`() {
        assertEquals(DataError.NotFound, http(404, "code=pokemon_not_found").toNetworkDataError(parser))
    }

    @Test
    fun `SerializationException and IllegalArgumentException are Parse`() {
        val serialization = SerializationException("bad json")
        val illegal = IllegalArgumentException("bad dto")
        assertEquals(DataError.Network.Parse(serialization), serialization.toNetworkDataError())
        assertEquals(DataError.Network.Parse(illegal), illegal.toNetworkDataError())
    }

    @Test
    fun `anything else is Unexpected`() {
        val boom = IllegalStateException("boom")
        assertEquals(DataError.Unexpected(boom), boom.toNetworkDataError())
        assertTrue(RuntimeException().toNetworkDataError() is DataError.Unexpected)
    }
}
