package com.khangtm.pokepoke.feature.auth.api

import com.khangtm.pokepoke.core.common.AppResult
import kotlinx.coroutines.flow.Flow

/** Used by favourite, profile (and the auth interceptor). Emits again on every login / logout. */
fun interface ObserveAuthStateUseCase {
    operator fun invoke(): Flow<AppResult<AuthState>>
}

/**
 * Used by profile. Clears the session and runs every [SessionCleaner].
 * The session is cleared first; whatever fails, the remaining steps still run; the first error is returned.
 */
fun interface LogoutUseCase {
    suspend operator fun invoke(): AppResult<Unit>
}

/**
 * Used by profile, when the tab turns "signed in": `GET v1/me`, then the stored `displayName` / `email` are replaced by the
 * server's. A `Failure` (offline, server error) leaves the stored data as it is; the caller ignores it.
 */
fun interface RefreshAccountUseCase {
    suspend operator fun invoke(): AppResult<Unit>
}

/** Used by profile (Sessions screen). `GET v1/me/sessions`: this device first, then the most recently used. */
fun interface GetSessionsUseCase {
    suspend operator fun invoke(): AppResult<List<DeviceSession>>
}

/**
 * Used by profile (Sessions screen). `DELETE v1/me/sessions/{id}`; a session the server no longer has (`404 not_found`)
 * counts as already signed out, so it is `Success` too.
 */
fun interface RevokeSessionUseCase {
    suspend operator fun invoke(sessionId: String): AppResult<Unit>
}
