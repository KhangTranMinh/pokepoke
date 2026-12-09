package com.khangtm.pokepoke.feature.auth.impl.domain

import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.network.create
import com.khangtm.pokepoke.core.network.createTestApiServiceFactory
import com.khangtm.pokepoke.core.securestorage.api.FakeSecureStorageFactory
import com.khangtm.pokepoke.feature.auth.api.AuthState
import com.khangtm.pokepoke.feature.auth.api.Session
import com.khangtm.pokepoke.feature.auth.api.SessionCleaner
import com.khangtm.pokepoke.feature.auth.api.SessionInitializer
import com.khangtm.pokepoke.feature.auth.impl.data.AuthApi
import com.khangtm.pokepoke.feature.auth.impl.data.AuthRepositoryImpl
import com.khangtm.pokepoke.feature.auth.impl.data.SessionTokenCache
import com.khangtm.pokepoke.feature.auth.impl.data.TestErrorCodeParser
import com.khangtm.pokepoke.feature.auth.impl.data.errorJson
import com.khangtm.pokepoke.feature.auth.impl.data.json
import com.khangtm.pokepoke.feature.auth.impl.data.loginResultJson
import com.khangtm.pokepoke.feature.auth.impl.network.BearerInterceptor
import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AuthUseCasesTest {

    private lateinit var server: MockWebServer
    private val factory = FakeSecureStorageFactory()
    private val store = factory.create(AuthRepositoryImpl.STORE_NAME)
    private val cache = SessionTokenCache(factory)
    private lateinit var repository: AuthRepositoryImpl
    private lateinit var login: LoginUseCaseImpl
    private lateinit var observe: ObserveAuthStateUseCaseImpl
    private val appScope = CoroutineScope(UnconfinedTestDispatcher())
    private val session = Session("0190d0f2-aaaa", "ash@example.com", "Ash", 42L)

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
        // The real Bearer interceptor, so logout shows the token goes out with the request; 401 handling is not under test here.
        val bearer = BearerInterceptor(cache, { error("not used") }, CoroutineScope(UnconfinedTestDispatcher()))
        val api = createTestApiServiceFactory(server.url("/").toString(), setOf(bearer)).create<AuthApi>()
        repository = AuthRepositoryImpl(factory, api, cache, TestErrorCodeParser) { 42L }
        login = LoginUseCaseImpl(repository, emptySet(), appScope)
        observe = ObserveAuthStateUseCaseImpl(repository)
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun loginWith(vararg initializers: SessionInitializer) = LoginUseCaseImpl(repository, initializers.toSet(), appScope)

    private fun clearLocally(vararg cleaners: SessionCleaner) = ClearSessionLocallyUseCaseImpl(repository, cleaners.toSet())

    private fun logout(vararg cleaners: SessionCleaner) = LogoutUseCaseImpl(repository, clearLocally(*cleaners))

    // --- Login -----------------------------------------------------------------------------------------------

    @Test
    fun `a valid token saves the session and returns LoggedIn`() = runTest {
        server.enqueue(json(200, loginResultJson()))

        assertEquals(AppResult.Success(LoginOutcome.LoggedIn(session)), login("g-token"))
        assertEquals("q8V-token", store.get(AuthRepositoryImpl.KEY_TOKEN))
    }

    @Test
    fun `initializers run after a login, with the new token already stored, and a failure does not block it`() = runTest {
        server.enqueue(json(200, loginResultJson()))
        val calls = mutableListOf<String?>()
        val ok = SessionInitializer {
            calls += store.get(AuthRepositoryImpl.KEY_TOKEN)
            AppResult.Success(Unit)
        }
        val failing = SessionInitializer {
            calls += "failing"
            AppResult.Failure(AppError.NoConnection)
        }

        assertEquals(AppResult.Success(LoginOutcome.LoggedIn(session)), loginWith(failing, ok)("g-token"))

        assertEquals(setOf("failing", "q8V-token"), calls.toSet())
        assertEquals(2, calls.size)
        assertEquals("q8V-token", store.get(AuthRepositoryImpl.KEY_TOKEN))
    }

    @Test
    fun `a hanging initializer does not hold the login back`() = runTest {
        server.enqueue(json(200, loginResultJson()))
        val started = CompletableDeferred<Unit>()
        val hang = SessionInitializer {
            started.complete(Unit)
            awaitCancellation()
        }

        assertEquals(AppResult.Success(LoginOutcome.LoggedIn(session)), loginWith(hang)("g-token"))

        assertTrue(started.isCompleted)
        appScope.cancel()
    }

    @Test
    fun `initializers do not run when the login fails`() = runTest {
        var called = 0
        val initializer = SessionInitializer {
            called++
            AppResult.Success(Unit)
        }
        server.enqueue(errorJson(401, "invalid_google_token"))
        loginWith(initializer)("bad")
        server.enqueue(errorJson(429, "rate_limited"))
        loginWith(initializer)("t")
        assertEquals(0, called)
    }

    @Test
    fun `401 invalid_google_token is the InvalidGoogleToken outcome and writes nothing`() = runTest {
        server.enqueue(errorJson(401, "invalid_google_token"))

        assertEquals(AppResult.Success(LoginOutcome.InvalidGoogleToken), login("bad"))
        assertEquals(false, store.hasBeenWritten)
    }

    @Test
    fun `another 401 or other HTTP errors are Failure with the error code`() = runTest {
        server.enqueue(errorJson(401, "unauthorized"))
        server.enqueue(errorJson(409, "account_conflict"))
        server.enqueue(errorJson(429, "rate_limited"))

        assertEquals(AppResult.Failure(AppError.Server(401, "unauthorized")), login("t"))
        assertEquals(AppResult.Failure(AppError.Server(409, "account_conflict")), login("t"))
        assertEquals(AppResult.Failure(AppError.Server(429, "rate_limited")), login("t"))
    }

    @Test
    fun `an unknown status is Failure Unknown`() = runTest {
        server.enqueue(json(200, """{"status":"mfa_required"}"""))

        assertTrue((login("t") as AppResult.Failure).error is AppError.Unknown)
    }

    @Test
    fun `a storage error while saving is a Failure`() = runTest {
        server.enqueue(json(200, loginResultJson()))
        val cause = IllegalStateException("disk full")
        store.failWith = cause

        assertEquals(AppResult.Failure(AppError.Unknown(cause)), login("t"))
    }

    // --- ObserveAuthState --------------------------------------------------------------------------------------

    @Test
    fun `observe emits LoggedOut, then LoggedIn after login, then LoggedOut after logout`() = runTest {
        server.enqueue(json(200, loginResultJson()))
        server.enqueue(MockResponse.Builder().code(204).build())

        // Turbine waits for each item: the answer of the server comes back on an OkHttp thread.
        observe().test {
            assertEquals(AppResult.Success(AuthState.LoggedOut), awaitItem())
            login("g")
            assertEquals(AppResult.Success(AuthState.LoggedIn(session)), awaitItem())
            logout()()
            assertEquals(AppResult.Success(AuthState.LoggedOut), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `observe maps a storage error to Failure`() = runTest {
        store.failWith = IllegalStateException("decrypt")

        // The exception may be copied (stack trace recovery) on its way through the flow: compare type and message.
        val error = (observe().first() as AppResult.Failure).error
        assertEquals("decrypt", (error as AppError.Unknown).cause?.message)
    }

    // --- Logout --------------------------------------------------------------------------------------------------

    @Test
    fun `logout calls the API with the token, then clears the session and every cleaner`() = runTest {
        server.enqueue(json(200, loginResultJson()))
        server.enqueue(MockResponse.Builder().code(204).build())
        login("g")
        server.takeRequest()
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
        val request = server.takeRequest()
        assertEquals("/v1/auth/logout", request.url.encodedPath)
        assertEquals("Bearer q8V-token", request.headers["Authorization"])
        assertEquals(setOf("a", "b"), calls.toSet())
        assertEquals(AppResult.Success(AuthState.LoggedOut), observe().first())
        assertNull(cache.current())
    }

    @Test
    fun `logout still clears everything when the API fails`() = runTest {
        server.enqueue(json(200, loginResultJson()))
        server.enqueue(errorJson(500, "internal_error"))
        login("g")
        var cleaned = false

        val result = logout({
            cleaned = true
            AppResult.Success(Unit)
        })()

        assertEquals(AppResult.Success(Unit), result)
        assertTrue(cleaned)
        assertEquals(AppResult.Success(AuthState.LoggedOut), observe().first())
    }

    @Test
    fun `logout still clears everything when the device is offline`() = runTest {
        server.enqueue(json(200, loginResultJson()))
        login("g")
        server.close()

        assertEquals(AppResult.Success(Unit), logout()())
        assertEquals(AppResult.Success(AuthState.LoggedOut), observe().first())
    }

    // --- Clear locally ---------------------------------------------------------------------------------------------

    @Test
    fun `clearing locally does not call the API`() = runTest {
        server.enqueue(json(200, loginResultJson()))
        login("g")
        server.takeRequest()

        assertEquals(AppResult.Success(Unit), clearLocally()())

        assertEquals(1, server.requestCount)
        assertEquals(AppResult.Success(AuthState.LoggedOut), observe().first())
    }

    @Test
    fun `cancelling the caller does not stop the cleaners`() = runTest {
        val started = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        var finished = false
        val job = launch {
            clearLocally({
                started.complete(Unit)
                finish.await()
                finished = true
                AppResult.Success(Unit)
            })()
        }
        started.await()

        job.cancel()
        finish.complete(Unit)
        job.join()

        assertTrue(finished)
        assertEquals(AppResult.Success(AuthState.LoggedOut), observe().first())
    }

    @Test
    fun `a failing cleaner does not stop the others and its error is returned`() = runTest {
        val error = AppError.Unknown(IllegalStateException("db"))
        var otherCalled = false

        val result = clearLocally(
            { AppResult.Failure(error) },
            {
                otherCalled = true
                AppResult.Success(Unit)
            },
        )()

        assertEquals(AppResult.Failure(error), result)
        assertTrue(otherCalled)
    }

    @Test
    fun `a failing clearSession still runs the cleaners and its error is the first one`() = runTest {
        val cause = IllegalStateException("disk")
        store.failWith = cause
        var cleanerCalled = false

        val result = clearLocally(
            {
                cleanerCalled = true
                AppResult.Failure(AppError.NotFound)
            },
        )()

        assertEquals(AppResult.Failure(AppError.Unknown(cause)), result)
        assertTrue(cleanerCalled)
    }

    @Test
    fun `clearing with no cleaner succeeds`() = runTest {
        assertEquals(AppResult.Success(Unit), clearLocally()())
    }
}
