package com.khangtm.pokepoke.core.network

/**
 * Reads a machine-readable error code out of an HTTP error body. `:core:network` knows no backend format; the app
 * (through `:business:data`) supplies the parser for its own server. Return null when [body] has no code.
 */
fun interface HttpErrorCodeParser {
    fun parse(body: String): String?

    companion object {
        /** Default: never finds a code. */
        val None: HttpErrorCodeParser = HttpErrorCodeParser { null }
    }
}
