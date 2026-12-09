package com.khangtm.pokepoke.core.network

import com.khangtm.pokepoke.core.common.DataError
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

private const val HTTP_NOT_FOUND = 404

/** Largest part of an error body that is read for the error code. */
internal const val MAX_ERROR_BODY_BYTES = 16L * 1024

/**
 * Use in a Repository that calls Retrofit: `dataResultOf({ it.toNetworkDataError(parser) }) { api.xxx() }`.
 *
 * - [HttpException] 404 → `NotFound`; other codes → `Network.Http(code, errorCode)`, where `errorCode` is what [parser]
 *   finds in the first 16 KB of the error body (null when there is no body, it cannot be read, or the parser fails)
 * - [SocketTimeoutException] → `Network.Timeout`; other [IOException] → `Network.NoConnection`
 * - [SerializationException], [IllegalArgumentException] → `Network.Parse(e)`
 * - anything else → `Unexpected(e)`
 */
fun Throwable.toNetworkDataError(parser: HttpErrorCodeParser = HttpErrorCodeParser.None): DataError = when (this) {
    is HttpException ->
        if (code() == HTTP_NOT_FOUND) DataError.NotFound else DataError.Network.Http(code(), errorCode(parser))
    is SocketTimeoutException -> DataError.Network.Timeout
    is IOException -> DataError.Network.NoConnection
    is SerializationException, is IllegalArgumentException -> DataError.Network.Parse(this)
    else -> DataError.Unexpected(this)
}

/** Reading the code is best effort: it must never hide the HTTP error itself, so any failure here means "no code". */
private fun HttpException.errorCode(parser: HttpErrorCodeParser): String? {
    val source = response()?.errorBody()?.source() ?: return null
    return try {
        source.request(MAX_ERROR_BODY_BYTES)
        val body = source.buffer.readUtf8(minOf(source.buffer.size, MAX_ERROR_BODY_BYTES))
        if (body.isEmpty()) null else parser.parse(body)
    } catch (e: Exception) {
        null
    }
}
