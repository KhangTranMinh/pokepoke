package com.khangtm.pokepoke.debugtool.network

/** One recorded HTTP call. [responseCode] is null and [error] is set when the call failed before a response. */
internal data class NetworkLogEntry(
    val id: Long,
    val method: String,
    val url: String,
    val path: String,
    val requestHeaders: List<Pair<String, String>>,
    val requestBody: String?,
    val responseCode: Int?,
    val responseHeaders: List<Pair<String, String>>,
    val responseBody: String?,
    val error: String?,
    val durationMs: Long,
    val timestampMs: Long,
) {
    val statusClass: StatusClass
        get() = when (responseCode) {
            null -> StatusClass.ERROR
            in 200..299 -> StatusClass.SUCCESS
            in 400..499 -> StatusClass.CLIENT_ERROR
            in 500..599 -> StatusClass.SERVER_ERROR
            else -> StatusClass.OTHER
        }
}

internal enum class StatusClass { SUCCESS, CLIENT_ERROR, SERVER_ERROR, ERROR, OTHER }
