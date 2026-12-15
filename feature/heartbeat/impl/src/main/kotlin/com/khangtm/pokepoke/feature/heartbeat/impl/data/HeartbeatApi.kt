package com.khangtm.pokepoke.feature.heartbeat.impl.data

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.POST

/** Backend `docs/api.md` §11.1. `204` with an empty body; the backend never answers `401` here. */
internal interface HeartbeatApi {
    @POST("v1/heartbeat")
    suspend fun send(@Body body: HeartbeatRequestDto)
}

@Serializable
internal data class HeartbeatRequestDto(
    val installationId: String,
    val platform: String,
    val flavor: String,
    val appVersion: String,
    val buildNumber: Long,
    val osVersion: String,
    val deviceModel: String,
    val locale: String,
    val pushEnabled: Boolean,
)
