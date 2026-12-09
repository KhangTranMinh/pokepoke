package com.khangtm.pokepoke.feature.auth.impl.data

import com.khangtm.pokepoke.feature.auth.impl.network.BearerInterceptor
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.POST

/** Pokepoke backend endpoints (backend `docs/api.md` §4.6, §4.9) used by [AuthRepositoryImpl]. */
internal interface AuthApi {
    /** No `Authorization` header: the user is signing in, and a 401 here must not end an old session by mistake. */
    @Headers("${BearerInterceptor.SKIP_AUTH_HEADER}: true")
    @POST("v1/auth/google")
    suspend fun loginWithGoogle(@Body body: GoogleLoginRequestDto): LoginResultDto

    /** `204` with an empty body, also for a token that is no longer valid. */
    @POST("v1/auth/logout")
    suspend fun logout()
}

@Serializable
internal data class GoogleLoginRequestDto(val idToken: String)

/**
 * Backend `LoginResult`. Phase 1 is always `authenticated`; any other [status] (e.g. `mfa_required` later) is an error
 * for this app version (api.md §8), so [session] and [user] are optional here.
 */
@Serializable
internal data class LoginResultDto(
    val status: String,
    val session: SessionDto? = null,
    val user: UserDto? = null,
)

@Serializable
internal data class SessionDto(val token: String, val expiresAt: String)

@Serializable
internal data class UserDto(val id: String, val email: String, val displayName: String)
