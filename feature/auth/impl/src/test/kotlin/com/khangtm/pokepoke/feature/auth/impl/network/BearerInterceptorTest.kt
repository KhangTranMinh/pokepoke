package com.khangtm.pokepoke.feature.auth.impl.network

import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.network.createTestApiServiceFactory
import com.khangtm.pokepoke.core.securestorage.api.FakeSecureStorageFactory
import com.khangtm.pokepoke.feature.auth.impl.data.AuthApi
import com.khangtm.pokepoke.feature.auth.impl.data.GoogleLoginRequestDto
import com.khangtm.pokepoke.feature.auth.impl.data.SessionTokenCache
import com.khangtm.pokepoke.feature.auth.impl.data.errorJson
import com.khangtm.pokepoke.feature.auth.impl.data.json
import com.khangtm.pokepoke.feature.auth.impl.data.loginResultJson
import com.khangtm.pokepoke.feature.auth.impl.domain.ClearSessionLocallyUseCase
import com.khangtm.pokepoke.core.network.create
import dagger.Lazy
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException

@OptIn(ExperimentalCoroutinesApi::class)
class BearerInterceptorTest {

    private lateinit var server: MockWebServer
    private val cache = SessionTokenCache(FakeSecureStorageFactory())
    private var clearCalls = 0
    private val scope = TestScope(UnconfinedTestDispatcher())

    private lateinit var api: AuthApi

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
        val clear = ClearSessionLocallyUseCase {
            clearCalls++
            AppResult.Success(Unit)
        }
        val interceptor = BearerInterceptor(cache, Lazy { clear }, scope)
        api = createTestApiServiceFactory(server.url("/").toString(), setOf(interceptor)).create<AuthApi>()
    }

    /** The HTTP error the call fails with (a 4xx / 5xx), or `null` when it succeeds. */
    private suspend fun failureOf(call: suspend () -> Unit): HttpException? = try {
        call()
        null
    } catch (e: HttpException) {
        e
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun `adds the Bearer token while a session exists`() = runTest {
        cache.set("tok-1")
        server.enqueue(MockResponse.Builder().code(204).build())

        api.logout()

        assertEquals("Bearer tok-1", server.takeRequest().headers["Authorization"])
    }

    @Test
    fun `sends no Authorization header without a session`() = runTest {
        server.enqueue(MockResponse.Builder().code(204).build())

        api.logout()

        assertNull(server.takeRequest().headers["Authorization"])
    }

    @Test
    fun `the login request carries no token and no internal header even with a session`() = runTest {
        cache.set("tok-1")
        server.enqueue(json(200, loginResultJson()))

        api.loginWithGoogle(GoogleLoginRequestDto("g"))

        val request = server.takeRequest()
        assertNull(request.headers["Authorization"])
        assertNull(request.headers[BearerInterceptor.SKIP_AUTH_HEADER])
    }

    @Test
    fun `401 to a request with the token ends the local session once`() = runTest {
        cache.set("tok-1")
        server.enqueue(errorJson(401, "unauthorized"))
        server.enqueue(errorJson(401, "unauthorized"))

        repeat(2) { failureOf { api.logout() } }

        assertEquals(1, clearCalls)
        assertNull(cache.current())
    }

    @Test
    fun `401 is still returned to the caller`() = runTest {
        cache.set("tok-1")
        server.enqueue(errorJson(401, "unauthorized"))

        val error = failureOf { api.logout() }

        assertEquals(401, error?.code())
    }

    @Test
    fun `401 to a request without the token does nothing`() = runTest {
        server.enqueue(errorJson(401, "unauthorized"))

        failureOf { api.logout() }

        assertEquals(0, clearCalls)
    }

    @Test
    fun `401 to the login request does not end an existing session`() = runTest {
        cache.set("tok-1")
        server.enqueue(errorJson(401, "invalid_google_token"))

        failureOf { api.loginWithGoogle(GoogleLoginRequestDto("bad")) }

        assertEquals(0, clearCalls)
        assertEquals("tok-1", cache.current())
    }

    @Test
    fun `other errors keep the session`() = runTest {
        cache.set("tok-1")
        server.enqueue(errorJson(500, "internal_error"))

        failureOf { api.logout() }

        assertEquals(0, clearCalls)
        assertEquals("tok-1", cache.current())
    }

    /** Same shape as the heartbeat endpoint (backend api.md §11): the real API lives in `:feature:heartbeat:impl`. */
    private interface HeartbeatLikeApi {
        @retrofit2.http.POST("v1/heartbeat")
        suspend fun send()
    }

    @Test
    fun `401 from v1 heartbeat keeps the session and still carries the token`() = runTest {
        cache.set("tok-1")
        server.enqueue(errorJson(401, "unauthorized"))
        val heartbeat = createTestApiServiceFactory(
            server.url("/").toString(),
            setOf(BearerInterceptor(cache, Lazy { ClearSessionLocallyUseCase { clearCalls++; AppResult.Success(Unit) } }, scope)),
        ).create<HeartbeatLikeApi>()

        try {
            heartbeat.send()
        } catch (e: HttpException) {
            assertEquals(401, e.code())
        }

        assertEquals("Bearer tok-1", server.takeRequest().headers["Authorization"])
        assertEquals(0, clearCalls)
        assertEquals("tok-1", cache.current())
    }
}
