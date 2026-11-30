package com.khangtm.pokepoke.feature.auth.impl.domain

import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.common.map
import com.khangtm.pokepoke.core.common.toAppResult
import com.khangtm.pokepoke.feature.auth.api.AuthState
import com.khangtm.pokepoke.feature.auth.api.LogoutUseCase
import com.khangtm.pokepoke.feature.auth.api.ObserveAuthStateUseCase
import com.khangtm.pokepoke.feature.auth.api.Session
import com.khangtm.pokepoke.feature.auth.api.SessionCleaner
import com.khangtm.pokepoke.feature.auth.impl.data.AuthRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Business result of a login attempt (layers.md §3). A technical error is a `Failure`, not an outcome. */
internal sealed interface LoginOutcome {
    data class LoggedIn(val session: Session) : LoginOutcome
    data object InvalidCredentials : LoginOutcome
}

internal fun interface LoginUseCase {
    suspend operator fun invoke(username: String, password: String): AppResult<LoginOutcome>
}

/** Simulates the server: only `admin` / `admin` is accepted (the username is trimmed). */
internal class LoginUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
    private val tokenGenerator: TokenGenerator,
    private val clock: Clock,
) : LoginUseCase {

    override suspend fun invoke(username: String, password: String): AppResult<LoginOutcome> {
        if (username.trim() != VALID_USERNAME || password != VALID_PASSWORD) {
            return AppResult.Success(LoginOutcome.InvalidCredentials)
        }
        val session = Session(username = VALID_USERNAME, loggedInAtEpochMillis = clock.nowMillis())
        return repository.saveSession(tokenGenerator.generate(), session)
            .toAppResult()
            .map { LoginOutcome.LoggedIn(session) }
    }

    internal companion object {
        const val VALID_USERNAME = "admin"
        const val VALID_PASSWORD = "admin"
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

/** Clears the session first, then every cleaner; keeps going after an error and returns the first one. */
internal class LogoutUseCaseImpl @Inject constructor(
    private val repository: AuthRepository,
    private val cleaners: @JvmSuppressWildcards Set<SessionCleaner>,
) : LogoutUseCase {

    override suspend fun invoke(): AppResult<Unit> {
        val results = buildList {
            add(repository.clearSession().toAppResult())
            cleaners.forEach { add(it.clear()) }
        }
        return results.filterIsInstance<AppResult.Failure>().firstOrNull() ?: AppResult.Success(Unit)
    }
}
