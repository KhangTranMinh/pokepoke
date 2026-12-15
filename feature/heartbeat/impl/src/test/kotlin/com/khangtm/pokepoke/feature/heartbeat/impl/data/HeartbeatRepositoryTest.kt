package com.khangtm.pokepoke.feature.heartbeat.impl.data

import com.khangtm.pokepoke.core.common.DataError
import com.khangtm.pokepoke.core.common.DataResult
import com.khangtm.pokepoke.core.network.HttpErrorCodeParser
import com.khangtm.pokepoke.core.network.create
import com.khangtm.pokepoke.core.network.createTestApiServiceFactory
import com.khangtm.pokepoke.core.storage.api.FakeKeyValueStoreFactory
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.SocketEffect
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class HeartbeatRepositoryTest {

    private lateinit var server: MockWebServer
    private val storeFactory = FakeKeyValueStoreFactory()
    private val store = storeFactory.create(HeartbeatRepositoryImpl.STORE_NAME)
    private lateinit var repository: HeartbeatRepositoryImpl

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
        repository = newRepository()
    }

    private fun newRepository() = HeartbeatRepositoryImpl(
        storeFactory,
        createTestApiServiceFactory(server.url("/").toString()).create<HeartbeatApi>(),
        HttpErrorCodeParser.None,
    )

    @After
    fun tearDown() {
        server.close()
    }

    private fun noContent() = MockResponse.Builder().code(204).build()

    private fun takeBody(): JsonObject = Json.parseToJsonElement(server.takeRequest().body!!.utf8()).jsonObject

    @Test
    fun `posts v1 heartbeat with exactly the fields of api md 11`() = runTest {
        server.enqueue(noContent())

        val result = repository.send(deviceInfo())

        assertEquals(DataResult.Success(Unit), result)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v1/heartbeat", request.url.encodedPath)
        val body = Json.parseToJsonElement(request.body!!.utf8()).jsonObject
        assertEquals(
            setOf("installationId", "platform", "flavor", "appVersion", "buildNumber", "osVersion", "deviceModel", "locale", "pushEnabled"),
            body.keys,
        )
        assertEquals("android", body.getValue("platform").jsonPrimitive.content)
        assertEquals("dev", body.getValue("flavor").jsonPrimitive.content)
        assertEquals("1.5.0", body.getValue("appVersion").jsonPrimitive.content)
        assertEquals(501L, body.getValue("buildNumber").jsonPrimitive.long)
        assertEquals("16", body.getValue("osVersion").jsonPrimitive.content)
        assertEquals("Pixel 9", body.getValue("deviceModel").jsonPrimitive.content)
        assertEquals("vi", body.getValue("locale").jsonPrimitive.content)
        assertTrue(body.getValue("pushEnabled").jsonPrimitive.boolean)
    }

    @Test
    fun `installation id is a UUID v4 made once and sent every time`() = runTest {
        repeat(2) { server.enqueue(noContent()) }

        repository.send(deviceInfo())
        // A new repository over the same storage (a new process) must see the same id.
        newRepository().send(deviceInfo(locale = "en"))

        val first = takeBody().getValue("installationId").jsonPrimitive.content
        val second = takeBody().getValue("installationId").jsonPrimitive.content
        assertEquals(first, second)
        assertEquals(first, store.observeStringNow(HeartbeatRepositoryImpl.KEY_INSTALLATION_ID))
        assertEquals(4, UUID.fromString(first).version())
    }

    @Test
    fun `another install gets another installation id`() = runTest {
        repeat(2) { server.enqueue(noContent()) }

        repository.send(deviceInfo())
        // Reinstall: storage is empty again.
        val other = HeartbeatRepositoryImpl(
            FakeKeyValueStoreFactory(),
            createTestApiServiceFactory(server.url("/").toString()).create<HeartbeatApi>(),
            HttpErrorCodeParser.None,
        )
        other.send(deviceInfo())

        assertNotEquals(takeBody().getValue("installationId"), takeBody().getValue("installationId"))
    }

    @Test
    fun `a 5xx is a failure result, not an exception`() = runTest {
        server.enqueue(MockResponse.Builder().code(503).build())

        val result = repository.send(deviceInfo())

        assertEquals(DataResult.Failure(DataError.Network.Http(503)), result)
    }

    @Test
    fun `a 401 is a failure result, not an exception`() = runTest {
        server.enqueue(MockResponse.Builder().code(401).build())

        val result = repository.send(deviceInfo())

        assertEquals(DataResult.Failure(DataError.Network.Http(401)), result)
    }

    @Test
    fun `a network error is a failure result, not an exception`() = runTest {
        server.enqueue(MockResponse.Builder().onRequestStart(SocketEffect.CloseSocket()).build())

        val result = repository.send(deviceInfo())

        assertTrue(result is DataResult.Failure)
    }

    @Test
    fun `a storage error is a failure result`() = runTest {
        store.failWith = IllegalStateException("disk")

        assertTrue(repository.send(deviceInfo()) is DataResult.Failure)
        assertTrue(repository.getLastSent() is DataResult.Failure)
        assertTrue(repository.saveLastSent(HeartbeatRecord(1, "x")) is DataResult.Failure)
    }

    @Test
    fun `last sent is empty first and returns what was saved`() = runTest {
        assertEquals(DataResult.Success(null), repository.getLastSent())

        repository.saveLastSent(HeartbeatRecord(1_000L, "u|vi|true"))

        assertEquals(DataResult.Success(HeartbeatRecord(1_000L, "u|vi|true")), repository.getLastSent())
    }

    @Test
    fun `send does not change the last sent record`() = runTest {
        server.enqueue(noContent())

        repository.send(deviceInfo())

        assertNull((repository.getLastSent() as DataResult.Success).value)
    }

    private suspend fun com.khangtm.pokepoke.core.storage.api.KeyValueStore.observeStringNow(key: String): String? =
        observeString(key).first()
}
