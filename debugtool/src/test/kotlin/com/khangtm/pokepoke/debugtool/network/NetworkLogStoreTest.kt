package com.khangtm.pokepoke.debugtool.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkLogStoreTest {

    @Test
    fun `keeps only the latest 500 entries by default`() {
        val store = NetworkLogStore()

        repeat(NetworkLogStore.DEFAULT_CAPACITY + 20) { store.add(entry(store.newId())) }

        val entries = store.entries.value
        assertEquals(500, entries.size)
        assertEquals(21L, entries.first().id)
        assertEquals(520L, entries.last().id)
    }

    @Test
    fun `clear empties the log`() {
        val store = NetworkLogStore(capacity = 3)
        store.add(entry(1))

        store.clear()

        assertTrue(store.entries.value.isEmpty())
    }

    @Test
    fun `ids are unique and increasing`() {
        val store = NetworkLogStore()

        assertEquals(listOf(1L, 2L, 3L), List(3) { store.newId() })
    }

    @Test
    fun `status class follows the response code`() {
        assertEquals(StatusClass.SUCCESS, entry(1, code = 204).statusClass)
        assertEquals(StatusClass.CLIENT_ERROR, entry(1, code = 404).statusClass)
        assertEquals(StatusClass.SERVER_ERROR, entry(1, code = 503).statusClass)
        assertEquals(StatusClass.ERROR, entry(1, code = null).statusClass)
        assertEquals(StatusClass.OTHER, entry(1, code = 302).statusClass)
    }
}

internal fun entry(
    id: Long,
    url: String = "https://example.com/pokemon/$id",
    code: Int? = 200,
    method: String = "GET",
) = NetworkLogEntry(
    id = id,
    method = method,
    url = url,
    path = url.substringAfter("example.com"),
    requestHeaders = listOf("Accept" to "application/json"),
    requestBody = null,
    responseCode = code,
    responseHeaders = listOf("Content-Type" to "application/json"),
    responseBody = """{"id":$id,"name":"pikachu"}""",
    error = null,
    durationMs = 42,
    timestampMs = 1_767_323_040_000L,
)
