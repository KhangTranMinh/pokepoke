package com.khangtm.pokepoke.feature.auth.impl.data

import com.khangtm.pokepoke.core.common.DataError
import com.khangtm.pokepoke.core.common.DataResult
import com.khangtm.pokepoke.core.network.createTestApiServiceFactory
import com.khangtm.pokepoke.core.network.create
import com.khangtm.pokepoke.core.securestorage.api.FakeSecureStorageFactory
import com.khangtm.pokepoke.feature.auth.api.Session
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AuthRepositoryTest {

    private lateinit var server: MockWebServer
    private val factory = FakeSecureStorageFactory()
    private val store = factory.create(AuthRepositoryImpl.STORE_NAME)
    private val cache = SessionTokenCache(factory)
    private val session = Session("0190d0f2-aaaa", "ash@example.com", "Ash", 1_700_000_000_000L)

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun repository(): AuthRepositoryImpl {
        val api = createTestApiServiceFactory(server.url("/").toString()).create<AuthApi>()
        return AuthRepositoryImpl(factory, api, cache, TestErrorCodeParser) { 1_700_000_000_000L }
    }

    private fun failure(error: DataError) = DataResult.Failure(error)

    // --- loginWithGoogle ---------------------------------------------------------------------------------------

    @Test
    fun `login posts the id token and stores the token, expiry and user`() = runTest {
        server.enqueue(json(200, loginResultJson()))
        val repository = repository()

        assertEquals(DataResult.Success(session), repository.loginWithGoogle("google-id-token"))

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v1/auth/google", request.url.encodedPath)
        assertEquals("""{"idToken":"google-id-token"}""", request.body?.utf8())
        assertEquals("q8V-token", store.get(AuthRepositoryImpl.KEY_TOKEN))
        assertEquals("2027-01-30T08:00:00Z", store.get(AuthRepositoryImpl.KEY_EXPIRES_AT))
        assertEquals("0190d0f2-aaaa", store.get(AuthRepositoryImpl.KEY_USER_ID))
        assertEquals("ash@example.com", store.get(AuthRepositoryImpl.KEY_EMAIL))
        assertEquals("Ash", store.get(AuthRepositoryImpl.KEY_DISPLAY_NAME))
        assertEquals("1700000000000", store.get(AuthRepositoryImpl.KEY_LOGGED_IN_AT))
        assertEquals("q8V-token", cache.current())
        assertEquals(DataResult.Success(session), repository.observeSession().first())
    }

    @Test
    fun `401 invalid_google_token is Http with its code and stores nothing`() = runTest {
        server.enqueue(errorJson(401, "invalid_google_token"))

        assertEquals(failure(DataError.Network.Http(401, "invalid_google_token")), repository().loginWithGoogle("bad"))

        assertEquals(false, store.hasBeenWritten)
        assertNull(cache.current())
    }

    @Test
    fun `409 and 429 keep the error code`() = runTest {
        server.enqueue(errorJson(409, "account_conflict"))
        server.enqueue(errorJson(429, "rate_limited"))
        val repository = repository()

        assertEquals(failure(DataError.Network.Http(409, "account_conflict")), repository.loginWithGoogle("t"))
        assertEquals(failure(DataError.Network.Http(429, "rate_limited")), repository.loginWithGoogle("t"))
        assertEquals(false, store.hasBeenWritten)
    }

    @Test
    fun `a status other than authenticated is a Parse error and stores nothing`() = runTest {
        server.enqueue(
            json(200, """{"status":"mfa_required","mfaToken":"z","mfaExpiresAt":"2026-12-01T08:05:00Z","methods":["totp"]}"""),
        )

        val error = (repository().loginWithGoogle("t") as DataResult.Failure).error

        assertTrue(error is DataError.Network.Parse)
        assertEquals(false, store.hasBeenWritten)
    }

    @Test
    fun `authenticated without a session or a user is a Parse error`() = runTest {
        server.enqueue(json(200, """{"status":"authenticated"}"""))

        assertTrue((repository().loginWithGoogle("t") as DataResult.Failure).error is DataError.Network.Parse)
    }

    @Test
    fun `a refused connection is NoConnection`() = runTest {
        server.close()

        assertEquals(failure(DataError.Network.NoConnection), repository().loginWithGoogle("t"))
    }

    @Test
    fun `a storage error while saving is Local Write and the token is not cached`() = runTest {
        server.enqueue(json(200, loginResultJson()))
        val cause = IllegalStateException("disk full")
        store.failWith = cause

        val result = repository().loginWithGoogle("t")

        assertEquals(failure(DataError.Local.Write(cause)), result)
        store.failWith = null
        assertNull(cache.current())
    }

    // --- logout ------------------------------------------------------------------------------------------------

    @Test
    fun `logout posts and accepts 204 without touching the local session`() = runTest {
        server.enqueue(json(200, loginResultJson()))
        server.enqueue(MockResponse.Builder().code(204).build())
        val repository = repository()
        repository.loginWithGoogle("t")
        server.takeRequest()

        assertEquals(DataResult.Success(Unit), repository.logout())

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v1/auth/logout", request.url.encodedPath)
        assertEquals(DataResult.Success(session), repository.observeSession().first())
    }

    @Test
    fun `logout error is a Failure`() = runTest {
        server.enqueue(errorJson(500, "internal_error"))

        assertEquals(failure(DataError.Network.Http(500, "internal_error")), repository().logout())
    }

    // --- session in storage --------------------------------------------------------------------------------------

    @Test
    fun `no session before anything was written`() = runTest {
        assertEquals(DataResult.Success(null), repository().observeSession().first())
    }

    @Test
    fun `clearSession removes everything and forgets the cached token`() = runTest {
        server.enqueue(json(200, loginResultJson()))
        val repository = repository()
        repository.loginWithGoogle("t")

        assertEquals(DataResult.Success(Unit), repository.clearSession())

        assertEquals(DataResult.Success(null), repository.observeSession().first())
        assertNull(store.get(AuthRepositoryImpl.KEY_TOKEN))
        assertNull(cache.current())
    }

    @Test
    fun `a half-written or corrupt session reads as signed out`() = runTest {
        store.put(AuthRepositoryImpl.KEY_USER_ID, "u1")
        store.put(AuthRepositoryImpl.KEY_EMAIL, "a@b.c")
        store.put(AuthRepositoryImpl.KEY_DISPLAY_NAME, "A")
        assertEquals(DataResult.Success(null), repository().observeSession().first())

        store.put(AuthRepositoryImpl.KEY_LOGGED_IN_AT, "not-a-number")
        assertEquals(DataResult.Success(null), repository().observeSession().first())
    }

    @Test
    fun `storage error while reading becomes Local Read`() = runTest {
        store.failWith = IllegalStateException("decrypt")

        // The exception may be copied (stack trace recovery) on its way through the flow: compare type and message.
        val error = (repository().observeSession().first() as DataResult.Failure).error
        assertEquals("decrypt", (error as DataError.Local.Read).cause.message)
        assertTrue(error.cause is IllegalStateException)
    }

    @Test
    fun `storage error while clearing becomes Local Write`() = runTest {
        val cause = IllegalStateException("disk full")
        store.failWith = cause

        assertEquals(failure(DataError.Local.Write(cause)), repository().clearSession())
    }

    @Test
    fun `works again once the storage recovers`() = runTest {
        store.failWith = IllegalStateException("disk")
        val repository = repository()
        assertTrue(repository.observeSession().first() is DataResult.Failure)

        store.failWith = null
        server.enqueue(json(200, loginResultJson()))
        assertEquals(DataResult.Success(session), repository.loginWithGoogle("t"))
        assertEquals(DataResult.Success(session), repository.observeSession().first())
    }

}
