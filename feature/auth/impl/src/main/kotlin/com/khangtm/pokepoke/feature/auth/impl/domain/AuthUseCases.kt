package com.khangtm.pokepoke.feature.auth.impl.domain

import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.common.ApplicationScope
import com.khangtm.pokepoke.core.common.DataError
import com.khangtm.pokepoke.core.common.DataResult
import com.khangtm.pokepoke.core.common.map
import com.khangtm.pokepoke.core.common.toAppResult
import com.khangtm.pokepoke.feature.auth.api.AuthState
import com.khangtm.pokepoke.feature.auth.api.DeviceSession
import com.khangtm.pokepoke.feature.auth.api.GetSessionsUseCase
import com.khangtm.pokepoke.feature.auth.api.LogoutUseCase
import com.khangtm.pokepoke.feature.auth.api.ObserveAuthStateUseCase
import com.khangtm.pokepoke.feature.auth.api.RefreshAccountUseCase
import com.khangtm.pokepoke.feature.auth.api.RevokeSessionUseCase
import com.khangtm.pokepoke.feature.auth.api.Session
import com.khangtm.pokepoke.feature.auth.api.SessionCleaner
import com.khangtm.pokepoke.feature.auth.api.SessionInitializer
import com.khangtm.pokepoke.feature.auth.impl.data.AuthRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Business result of a login attempt (layers.md §3). A technical error is a `Failure`, not an outcome. */
internal sealed interface LoginOutcome {
    data class LoggedIn(val session: Session) : LoginOutcome

    /** The backend refused the Google ID token (`401 invalid_google_token`). */
    data object InvalidGoogleToken : LoginOutcome
}

/** Signs in with the Google ID token the device gave; the backend creates the account on the first sign-in. */
internal fun interface LoginUseCase {
    suspend operator fun invoke(idToken: String): AppResult<LoginOutcome>
}

/**
 * After a successful login starts every [SessionInitializer] on the application scope and returns `LoggedIn` at once,
 * without waiting for them (T25f): a slow or hanging initializer never keeps the Login screen open, and a failure is
 * ignored. The session is already saved, so the initializers' requests carry the new Bearer token.
 */
internal class LoginUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
    private val initializers: @JvmSuppressWildcards Set<SessionInitializer>,
    @ApplicationScope private val scope: CoroutineScope,
) : LoginUseCase {

    override suspend fun invoke(idToken: String): AppResult<LoginOutcome> {
        val result = repository.loginWithGoogle(idToken)
        val error = (result as? DataResult.Failure)?.error
        if (error is DataError.Network.Http && error.code == HTTP_UNAUTHORIZED && error.errorCode == INVALID_GOOGLE_TOKEN) {
            return AppResult.Success(LoginOutcome.InvalidGoogleToken)
        }
        if (result is DataResult.Success) initializers.forEach { initializer -> scope.launch { initializer.onLoggedIn() } }
        return result.toAppResult().map { LoginOutcome.LoggedIn(it) }
    }

    private companion object {
        const val HTTP_UNAUTHORIZED = 401
        const val INVALID_GOOGLE_TOKEN = "invalid_google_token"
    }
}

internal class ObserveAuthStateUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
) : ObserveAuthStateUseCase {
    override fun invoke(): Flow<AppResult<AuthState>> =
        repository.observeSession().toAppResult().map { result ->
            result.map { session -> session?.let(AuthState::LoggedIn) ?: AuthState.LoggedOut }
        }
}

/**
 * Ends the session on this device only: clears it first, then every cleaner; keeps going after an error and returns
 * the first one. Used by logout and when the backend answers `401` to a request with the token (T25c).
 */
internal fun interface ClearSessionLocallyUseCase {
    suspend operator fun invoke(): AppResult<Unit>
}

internal class ClearSessionLocallyUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
    private val cleaners: @JvmSuppressWildcards Set<SessionCleaner>,
) : ClearSessionLocallyUseCase {

    /**
     * Not cancellable: the screen that started a logout can go away while a cleaner is still working (the Me tab is
     * left as soon as the session is gone); half a logout would leave the user's data on the device.
     */
    override suspend fun invoke(): AppResult<Unit> = withContext(NonCancellable) {
        val results = buildList {
            add(repository.clearSession().toAppResult())
            cleaners.forEach { add(it.clear()) }
        }
        results.filterIsInstance<AppResult.Failure>().firstOrNull() ?: AppResult.Success(Unit)
    }
}

/** `POST v1/auth/logout` first (an error or being offline is ignored), then [ClearSessionLocallyUseCase]. */
internal class LogoutUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
    private val clearSessionLocally: ClearSessionLocallyUseCase,
) : LogoutUseCase {

    override suspend fun invoke(): AppResult<Unit> {
        repository.logout()
        return clearSessionLocally()
    }
}

internal class RefreshAccountUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
) : RefreshAccountUseCase {
    override suspend fun invoke(): AppResult<Unit> = repository.refreshAccount().toAppResult()
}

/** This device first, then the most recently used (the server's order is not promised). */
internal class GetSessionsUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
) : GetSessionsUseCase {
    override suspend fun invoke(): AppResult<List<DeviceSession>> =
        repository.getSessions().toAppResult().map { sessions ->
            sessions.sortedWith(compareByDescending<DeviceSession> { it.isCurrent }.thenByDescending { it.lastUsedAtEpochMillis })
        }
}

/** `404 not_found` (`DataError.NotFound`) means the session is already gone, which is what the user asked for. */
internal class RevokeSessionUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
) : RevokeSessionUseCase {
    override suspend fun invoke(sessionId: String): AppResult<Unit> =
        when (val result = repository.revokeSession(sessionId)) {
            is DataResult.Failure ->
                if (result.error == DataError.NotFound) AppResult.Success(Unit) else result.toAppResult()
            is DataResult.Success -> result.toAppResult()
        }
}
