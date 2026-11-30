package com.khangtm.pokepoke.feature.auth.api

data class Session(val username: String, val loggedInAtEpochMillis: Long)

sealed interface AuthState {
    data object LoggedOut : AuthState
    data class LoggedIn(val session: Session) : AuthState
}
