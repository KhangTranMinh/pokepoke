package com.khangtm.pokepoke.feature.auth.api

import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.core.common.AppResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FakeAuthSessionTest {

    private val session = FakeAuthSession()
    private val loggedIn = AppResult.Success(AuthState.LoggedIn(Session("u1", "ash@example.com", "Ash", 1L)))

    @Test
    fun `starts logged out`() = runTest {
        assertEquals(AppResult.Success(AuthState.LoggedOut), session.observeAuthState().first())
    }

    @Test
    fun `successful logout counts and returns to logged out`() = runTest {
        session.state.value = loggedIn

        assertEquals(AppResult.Success(Unit), session.logout())

        assertEquals(1, session.logoutCount)
        assertEquals(AppResult.Success(AuthState.LoggedOut), session.observeAuthState().first())
    }

    @Test
    fun `failed logout keeps the state`() = runTest {
        session.state.value = loggedIn
        val failure = AppResult.Failure(AppError.Unknown())
        session.logoutResult = failure

        assertEquals(failure, session.logout())

        assertEquals(1, session.logoutCount)
        assertEquals(loggedIn, session.observeAuthState().first())
    }
}
