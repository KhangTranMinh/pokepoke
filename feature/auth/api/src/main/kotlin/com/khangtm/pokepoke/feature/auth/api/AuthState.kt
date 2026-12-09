package com.khangtm.pokepoke.feature.auth.api

/** The signed-in account (from the backend `User`) and when this device signed in. */
data class Session(
    val userId: String,
    val email: String,
    val displayName: String,
    val loggedInAtEpochMillis: Long,
)

sealed interface AuthState {
    data object LoggedOut : AuthState
    data class LoggedIn(val session: Session) : AuthState
}
