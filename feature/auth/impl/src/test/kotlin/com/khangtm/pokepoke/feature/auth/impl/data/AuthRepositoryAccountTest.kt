package com.khangtm.pokepoke.feature.auth.impl.data

import com.khangtm.pokepoke.core.common.DataError
import com.khangtm.pokepoke.core.common.DataResult
import com.khangtm.pokepoke.core.network.create
import com.khangtm.pokepoke.core.network.createTestApiServiceFactory
import com.khangtm.pokepoke.core.securestorage.api.FakeSecureStorageFactory
import com.khangtm.pokepoke.feature.auth.api.DeviceSession
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** `GET v1/me`, `GET v1/me/sessions` and `DELETE v1/me/sessions/{id}` of [AuthRepositoryImpl] (T25e). */
class AuthRepositoryAccountTest {

    private lateinit var server: MockWebServer
    private val factory = FakeSecureStorageFactory()
    private val store = factory.create(AuthRepositoryImpl.STORE_NAME)
    private val cache = SessionTokenCache(factory)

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
        return AuthRepositoryImpl(factory, api, cache, TestErrorCodeParser) { 1L }
    }

    private suspend fun signedIn() {
        store.put(AuthRepositoryImpl.KEY_TOKEN, "tok")
        store.put(AuthRepositoryImpl.KEY_EMAIL, "old@example.com")
        store.put(AuthRepositoryImpl.KEY_DISPLAY_NAME, "Old Name")
        store.put(AuthRepositoryImpl.KEY_LOGGED_IN_AT, "1700000000000")
        store.put(AuthRepositoryImpl.KEY_USER_ID, "0190d0f2-aaaa")
    }

    private fun userJson(id: String = "0190d0f2-aaaa") = """
        {"id":"$id","email":"ash@example.com","emailVerified":true,"displayName":"Ash Ketchum","hasPassword":false,
         "linkedProviders":["google"],"twoFactorEnabled":false,"createdAt":"2026-12-01T08:00:00Z"}
    """.trimIndent()

    // The shape of api.md section 5.
    private val sessionsJson = """
        {"items":[
          {"id":"s1","deviceName":"Google Pixel 9","createdAt":"2026-12-01T08:00:00Z","lastUsedAt":"2026-12-09T10:30:00Z","current":true},
          {"id":"s2","deviceName":"Samsung SM-S918B","createdAt":"2026-11-20T08:00:00.123Z","lastUsedAt":"2026-12-02T08:00:00Z","current":false}]}
    """.trimIndent()

    // --- refreshAccount ----------------------------------------------------------------------------------------

    @Test
    fun `refreshAccount gets v1 me and replaces the stored name and email`() = runTest {
        signedIn()
        server.enqueue(json(200, userJson()))

        assertEquals(DataResult.Success(Unit), repository().refreshAccount())

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/v1/me", request.url.encodedPath)
        assertEquals("ash@example.com", store.get(AuthRepositoryImpl.KEY_EMAIL))
        assertEquals("Ash Ketchum", store.get(AuthRepositoryImpl.KEY_DISPLAY_NAME))
        // Nothing else is touched.
        assertEquals("tok", store.get(AuthRepositoryImpl.KEY_TOKEN))
        assertEquals("1700000000000", store.get(AuthRepositoryImpl.KEY_LOGGED_IN_AT))
        assertEquals("0190d0f2-aaaa", store.get(AuthRepositoryImpl.KEY_USER_ID))
    }

    @Test
    fun `refreshAccount failure keeps the stored data`() = runTest {
        signedIn()
        server.enqueue(errorJson(503, "not_ready"))
        server.enqueue(errorJson(401, "unauthorized"))
        server.enqueue(MockResponse.Builder().code(200).body("not json").build())
        val repository = repository()

        assertEquals(DataResult.Failure(DataError.Network.Http(503, "not_ready")), repository.refreshAccount())
        assertEquals(DataResult.Failure(DataError.Network.Http(401, "unauthorized")), repository.refreshAccount())
        assertEquals(true, repository.refreshAccount() is DataResult.Failure)

        assertEquals("old@example.com", store.get(AuthRepositoryImpl.KEY_EMAIL))
        assertEquals("Old Name", store.get(AuthRepositoryImpl.KEY_DISPLAY_NAME))
    }

    @Test
    fun `refreshAccount writes nothing when nobody is signed in any more`() = runTest {
        // The user signed out while the request was in flight: the storage is empty when the answer arrives.
        server.enqueue(json(200, userJson()))

        assertEquals(DataResult.Success(Unit), repository().refreshAccount())

        assertEquals(false, store.hasBeenWritten)
    }

    @Test
    fun `refreshAccount ignores the answer for another user`() = runTest {
        signedIn()
        server.enqueue(json(200, userJson(id = "someone-else")))

        assertEquals(DataResult.Success(Unit), repository().refreshAccount())

        assertEquals("old@example.com", store.get(AuthRepositoryImpl.KEY_EMAIL))
    }

    // --- getSessions -------------------------------------------------------------------------------------------

    @Test
    fun `getSessions maps the backend list`() = runTest {
        server.enqueue(json(200, sessionsJson))

        val result = repository().getSessions()

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/v1/me/sessions", request.url.encodedPath)
        assertEquals(
            DataResult.Success(
                listOf(
                    DeviceSession("s1", "Google Pixel 9", 1_796_112_000_000L, 1_796_812_200_000L, isCurrent = true),
                    DeviceSession("s2", "Samsung SM-S918B", 1_795_161_600_123L, 1_796_198_400_000L, isCurrent = false),
                ),
            ),
            result,
        )
    }

    @Test
    fun `getSessions with no item is an empty list`() = runTest {
        server.enqueue(json(200, """{"items":[]}"""))

        assertEquals(DataResult.Success(emptyList<DeviceSession>()), repository().getSessions())
    }

    @Test
    fun `getSessions errors keep the http error code`() = runTest {
        server.enqueue(errorJson(401, "unauthorized"))
        server.enqueue(errorJson(429, "rate_limited"))
        val repository = repository()

        assertEquals(DataResult.Failure(DataError.Network.Http(401, "unauthorized")), repository.getSessions())
        assertEquals(DataResult.Failure(DataError.Network.Http(429, "rate_limited")), repository.getSessions())
    }

    @Test
    fun `a time that is not ISO-8601 is a Parse error`() = runTest {
        server.enqueue(
            json(200, """{"items":[{"id":"s1","deviceName":"X","createdAt":"yesterday","lastUsedAt":"now","current":false}]}"""),
        )

        val result = repository().getSessions()

        assertEquals(true, (result as DataResult.Failure).error is DataError.Network.Parse)
    }

    @Test
    fun `a refused connection is NoConnection`() = runTest {
        server.close()

        assertEquals(DataResult.Failure(DataError.Network.NoConnection), repository().getSessions())
    }

    // --- revokeSession -----------------------------------------------------------------------------------------

    @Test
    fun `revokeSession sends DELETE with the id and accepts 204`() = runTest {
        server.enqueue(MockResponse.Builder().code(204).build())

        assertEquals(DataResult.Success(Unit), repository().revokeSession("s2"))

        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/v1/me/sessions/s2", request.url.encodedPath)
    }

    @Test
    fun `revokeSession 404 is NotFound and other errors keep their code`() = runTest {
        server.enqueue(errorJson(404, "not_found"))
        server.enqueue(errorJson(429, "rate_limited"))
        val repository = repository()

        assertEquals(DataResult.Failure(DataError.NotFound), repository.revokeSession("gone"))
        assertEquals(DataResult.Failure(DataError.Network.Http(429, "rate_limited")), repository.revokeSession("s2"))
    }
}
