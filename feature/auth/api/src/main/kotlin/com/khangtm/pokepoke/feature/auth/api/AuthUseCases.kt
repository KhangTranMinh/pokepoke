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
