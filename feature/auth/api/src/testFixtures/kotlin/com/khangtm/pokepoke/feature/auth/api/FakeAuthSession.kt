package com.khangtm.pokepoke.feature.auth.api

import com.khangtm.pokepoke.core.common.AppResult
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * In-memory auth session for tests of modules that use [ObserveAuthStateUseCase] / [LogoutUseCase].
 * The two use cases have the same `invoke()` signature, so one class cannot implement both: use [observeAuthState]
 * and [logout].
 */
class FakeAuthSession {

    /** Emitted by [observeAuthState]; set it to simulate login, logout or an error. */
    val state = MutableStateFlow<AppResult<AuthState>>(AppResult.Success(AuthState.LoggedOut))

    /** Result of [logout]. */
    var logoutResult: AppResult<Unit> = AppResult.Success(Unit)

    var logoutCount: Int = 0
        private set

    val observeAuthState = ObserveAuthStateUseCase { state }

    /** A successful logout also sets [state] to `LoggedOut`. */
    val logout = LogoutUseCase {
        logoutCount++
        if (logoutResult is AppResult.Success) state.value = AppResult.Success(AuthState.LoggedOut)
        logoutResult
    }
}
