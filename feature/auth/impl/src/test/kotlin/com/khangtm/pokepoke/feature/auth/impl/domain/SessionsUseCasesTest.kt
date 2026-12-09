package com.khangtm.pokepoke.feature.auth.impl.domain

import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.network.create
import com.khangtm.pokepoke.core.network.createTestApiServiceFactory
import com.khangtm.pokepoke.core.securestorage.api.FakeSecureStorageFactory
import com.khangtm.pokepoke.feature.auth.api.DeviceSession
import com.khangtm.pokepoke.feature.auth.impl.data.AuthApi
import com.khangtm.pokepoke.feature.auth.impl.data.AuthRepositoryImpl
import com.khangtm.pokepoke.feature.auth.impl.data.SessionTokenCache
import com.khangtm.pokepoke.feature.auth.impl.data.TestErrorCodeParser
import com.khangtm.pokepoke.feature.auth.impl.data.errorJson
import com.khangtm.pokepoke.feature.auth.impl.data.json
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** [RefreshAccountUseCaseImpl], [GetSessionsUseCaseImpl], [RevokeSessionUseCaseImpl] over the real repository and a MockWebServer (T25e). */
class SessionsUseCasesTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: AuthRepositoryImpl
    private val factory = FakeSecureStorageFactory()

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
        val api = createTestApiServiceFactory(server.url("/").toString()).create<AuthApi>()
        repository = AuthRepositoryImpl(factory, api, SessionTokenCache(factory), TestErrorCodeParser) { 1L }
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun session(id: String, lastUsed: String, current: Boolean = false) =
        """{"id":"$id","deviceName":"Device $id","createdAt":"2026-11-01T00:00:00Z","lastUsedAt":"$lastUsed","current":$current}"""

    @Test
    fun `sessions are sorted with this device first, then the most recently used`() = runTest {
        server.enqueue(
            json(
                200,
                """{"items":[${session("old", "2026-12-01T00:00:00Z")},${session("here", "2026-11-05T00:00:00Z", true)},""" +
                    """${session("new", "2026-12-08T00:00:00Z")}]}""",
            ),
        )

        val result = GetSessionsUseCaseImpl(repository)() as AppResult.Success

        assertEquals(listOf("here", "new", "old"), result.value.map(DeviceSession::id))
    }

    @Test
    fun `a failure becomes the matching AppError`() = runTest {
        server.close()

        assertEquals(AppResult.Failure(AppError.NoConnection), GetSessionsUseCaseImpl(repository)())
    }

    @Test
    fun `revoke succeeds on 204`() = runTest {
        server.enqueue(MockResponse.Builder().code(204).build())

        assertEquals(AppResult.Success(Unit), RevokeSessionUseCaseImpl(repository)("s2"))
    }

    @Test
    fun `revoke treats 404 not_found as already signed out`() = runTest {
        server.enqueue(errorJson(404, "not_found"))

        assertEquals(AppResult.Success(Unit), RevokeSessionUseCaseImpl(repository)("gone"))
    }

    @Test
    fun `revoke with any other error is a Failure`() = runTest {
        server.enqueue(errorJson(429, "rate_limited"))
        server.enqueue(errorJson(401, "unauthorized"))
        val useCase = RevokeSessionUseCaseImpl(repository)

        assertEquals(AppResult.Failure(AppError.Server(429, "rate_limited")), useCase("s2"))
        assertEquals(AppResult.Failure(AppError.Server(401, "unauthorized")), useCase("s2"))
    }

    @Test
    fun `refreshAccount returns Success and a failure is a Failure`() = runTest {
        server.enqueue(json(200, """{"id":"u1","email":"a@b.c","displayName":"A"}"""))
        server.enqueue(errorJson(503, "not_ready"))
        val useCase = RefreshAccountUseCaseImpl(repository)

        assertEquals(AppResult.Success(Unit), useCase())
        assertEquals(AppResult.Failure(AppError.Server(503, "not_ready")), useCase())
    }
}
