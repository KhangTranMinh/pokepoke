package com.khangtm.pokepoke.feature.auth.impl.data

import com.khangtm.pokepoke.core.securestorage.api.FakeSecureStorageFactory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionTokenCacheTest {

    private val factory = FakeSecureStorageFactory()
    private val store = factory.create(AuthRepositoryImpl.STORE_NAME)
    private val cache = SessionTokenCache(factory)

    @Test
    fun `reads the stored token once and then answers from memory`() {
        runBlocking { store.put(AuthRepositoryImpl.KEY_TOKEN, "t1") }
        assertEquals("t1", cache.current())

        store.failWith = IllegalStateException("must not be read again")
        assertEquals("t1", cache.current())
    }

    @Test
    fun `no stored token is null`() {
        assertNull(cache.current())
    }

    @Test
    fun `a storage error reads as no token and is retried on the next call`() {
        runBlocking { store.put(AuthRepositoryImpl.KEY_TOKEN, "t1") }
        store.failWith = IllegalStateException("decrypt")
        assertNull(cache.current())

        store.failWith = null
        assertEquals("t1", cache.current())
    }

    @Test
    fun `set replaces the token and marks it loaded`() {
        store.failWith = IllegalStateException("must not be read")
        cache.set("t2")

        assertEquals("t2", cache.current())
        cache.set(null)
        assertNull(cache.current())
    }

    @Test
    fun `clearIfCurrent only succeeds once for the same token`() {
        cache.set("t1")

        assertFalse(cache.clearIfCurrent("other"))
        assertTrue(cache.clearIfCurrent("t1"))
        assertFalse(cache.clearIfCurrent("t1"))
        assertNull(cache.current())
    }
}
