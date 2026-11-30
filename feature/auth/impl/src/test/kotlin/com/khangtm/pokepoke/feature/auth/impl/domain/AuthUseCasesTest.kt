package com.khangtm.pokepoke.feature.auth.impl.domain

import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.securestorage.api.FakeSecureStorageFactory
import com.khangtm.pokepoke.feature.auth.api.AuthState
import com.khangtm.pokepoke.feature.auth.api.Session
import com.khangtm.pokepoke.feature.auth.api.SessionCleaner
import com.khangtm.pokepoke.feature.auth.impl.data.AuthRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthUseCasesTest {

    private val factory = FakeSecureStorageFactory()
    private val store = factory.create(AuthRepositoryImpl.STORE_NAME)
    private val repository = AuthRepositoryImpl(factory)
    private val login = LoginUseCaseImpl(repository, tokenGenerator = { "token-1" }, clock = { 42L })
    private val observe = ObserveAuthStateUseCaseImpl(repository)
    private val session = Session("admin", 42L)

    private fun logout(vararg cleaners: SessionCleaner) = LogoutUseCaseImpl(repository, cleaners.toSet())

    // --- Login -----------------------------------------------------------------------------------------------

    @Test
    fun `correct credentials save the session and return LoggedIn`() = runTest {
        val result = login("admin", "admin")

        assertEquals(AppResult.Success(LoginOutcome.LoggedIn(session)), result)
        assertEquals("token-1", store.get(AuthRepositoryImpl.KEY_TOKEN))
        assertEquals("admin", store.get(AuthRepositoryImpl.KEY_USERNAME))
        assertEquals("42", store.get(AuthRepositoryImpl.KEY_LOGGED_IN_AT))
    }

    @Test
    fun `the username is trimmed`() = runTest {
        assertEquals(AppResult.Success(LoginOutcome.LoggedIn(session)), login("  admin  ", "admin"))
    }

    @Test
    fun `wrong credentials return InvalidCredentials and write nothing`() = runTest {
        listOf("admin" to "wrong", "other" to "admin", "ADMIN" to "admin", "" to "", "admin" to "admin ").forEach {
            assertEquals(AppResult.Success(LoginOutcome.InvalidCredentials), login(it.first, it.second))
        }

        assertEquals(false, store.hasBeenWritten)
        assertNull(store.get(AuthRepositoryImpl.KEY_TOKEN))
    }

    @Test
    fun `a storage error while saving is a Failure`() = runTest {
        val cause = IllegalStateException("disk full")
        store.failWith = cause

        assertEquals(AppResult.Failure(AppError.Unknown(cause)), login("admin", "admin"))
    }

    // --- ObserveAuthState --------------------------------------------------------------------------------------

    @Test
    fun `observe emits LoggedOut, then LoggedIn after login, then LoggedOut after logout`() =
        runTest(UnconfinedTestDispatcher()) {
            val states = mutableListOf<AppResult<AuthState>>()
            val job = launch { observe().toList(states) }

            login("admin", "admin")
            logout()()
            job.cancel()

            assertEquals(
                listOf(
                    AppResult.Success(AuthState.LoggedOut),
                    AppResult.Success(AuthState.LoggedIn(session)),
                    AppResult.Success(AuthState.LoggedOut),
                ),
                states,
            )
        }

    @Test
    fun `observe maps a storage error to Failure`() = runTest {
        val cause = IllegalStateException("decrypt")
        store.failWith = cause

        // The exception may be copied (stack trace recovery) on its way through the flow: compare type and message.
        val error = (observe().first() as AppResult.Failure).error
        assertEquals("decrypt", (error as AppError.Unknown).cause?.message)
    }

    // --- Logout --------------------------------------------------------------------------------------------------

    @Test
    fun `logout clears the session and calls every cleaner`() = runTest {
        login("admin", "admin")
        val calls = mutableListOf<String>()

        val result = logout(
            {
                calls += "a"
                AppResult.Success(Unit)
            },
            {
                calls += "b"
                AppResult.Success(Unit)
            },
        )()

        assertEquals(AppResult.Success(Unit), result)
        assertEquals(setOf("a", "b"), calls.toSet())
        assertEquals(AppResult.Success(AuthState.LoggedOut), observe().first())
    }

    @Test
    fun `a failing cleaner does not stop the others and its error is returned`() = runTest {
        login("admin", "admin")
        val error = AppError.Unknown(IllegalStateException("db"))
        var otherCalled = false

        val result = logout(
            { AppResult.Failure(error) },
            {
                otherCalled = true
                AppResult.Success(Unit)
            },
        )()

        assertEquals(AppResult.Failure(error), result)
        assertTrue(otherCalled)
        assertEquals(AppResult.Success(AuthState.LoggedOut), observe().first())
    }

    @Test
    fun `a failing clearSession still runs the cleaners and its error is the first one`() = runTest {
        val cause = IllegalStateException("disk")
        store.failWith = cause
        var cleanerCalled = false

        val result = logout(
            {
                cleanerCalled = true
                AppResult.Failure(AppError.NotFound)
            },
        )()

        assertEquals(AppResult.Failure(AppError.Unknown(cause)), result)
        assertTrue(cleanerCalled)
    }

    @Test
    fun `logout with no cleaner succeeds`() = runTest {
        assertEquals(AppResult.Success(Unit), logout()())
    }
}
