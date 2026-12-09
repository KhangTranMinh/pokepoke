package com.khangtm.pokepoke.business.data.network

import com.khangtm.pokepoke.core.network.HttpErrorCodeParser
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import javax.inject.Inject

@Serializable
internal data class BackendErrorEnvelope(val error: BackendErrorBody? = null)

@Serializable
internal data class BackendErrorBody(val code: String? = null)

/**
 * Reads `error.code` from the Pokepoke backend's error body `{"error":{"code":"rate_limited","message":...}}`
 * (backend `docs/api.md` §7). `error.message` is never read: the client shows its own translated text for the code.
 * A body that is not that shape (empty, not JSON, no code) gives null.
 */
internal class BackendErrorCodeParser @Inject constructor() : HttpErrorCodeParser {

    private val json = Json { ignoreUnknownKeys = true }

    override fun parse(body: String): String? = try {
        json.decodeFromString<BackendErrorEnvelope>(body).error?.code?.takeIf { it.isNotBlank() }
    } catch (e: SerializationException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }
}
