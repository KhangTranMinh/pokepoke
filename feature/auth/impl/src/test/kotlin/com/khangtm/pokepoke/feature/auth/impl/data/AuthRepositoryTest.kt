package com.khangtm.pokepoke.feature.auth.impl.data

import com.khangtm.pokepoke.core.common.DataError
import com.khangtm.pokepoke.core.common.DataResult
import com.khangtm.pokepoke.core.securestorage.api.FakeSecureStorageFactory
import com.khangtm.pokepoke.feature.auth.api.Session
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthRepositoryTest {

    private val factory = FakeSecureStorageFactory()
    private val store = factory.create(AuthRepositoryImpl.STORE_NAME)
    private val repository = AuthRepositoryImpl(factory)
    private val session = Session(username = "admin", loggedInAtEpochMillis = 1_700_000_000_000L)

    @Test
    fun `no session before anything was written`() = runTest {
        assertEquals(DataResult.Success(null), repository.observeSession().first())
    }

    @Test
    fun `saveSession stores the token, username and time`() = runTest {
        assertEquals(DataResult.Success(Unit), repository.saveSession("token-1", session))

        assertEquals(DataResult.Success(session), repository.observeSession().first())
        assertEquals("token-1", store.get(AuthRepositoryImpl.KEY_TOKEN))
        assertEquals("admin", store.get(AuthRepositoryImpl.KEY_USERNAME))
        assertEquals("1700000000000", store.get(AuthRepositoryImpl.KEY_LOGGED_IN_AT))
    }

    @Test
    fun `clearSession removes everything`() = runTest {
        repository.saveSession("token-1", session)

        assertEquals(DataResult.Success(Unit), repository.clearSession())

        assertEquals(DataResult.Success(null), repository.observeSession().first())
        assertEquals(null, store.get(AuthRepositoryImpl.KEY_TOKEN))
    }

    @Test
    fun `a half-written or corrupt session reads as signed out`() = runTest {
        store.put(AuthRepositoryImpl.KEY_USERNAME, "admin")
        assertEquals(DataResult.Success(null), repository.observeSession().first())

        store.put(AuthRepositoryImpl.KEY_LOGGED_IN_AT, "not-a-number")
        assertEquals(DataResult.Success(null), repository.observeSession().first())
    }

    @Test
    fun `storage error while reading becomes Local Read`() = runTest {
        val cause = IllegalStateException("decrypt")
        store.failWith = cause

        // The exception may be copied (stack trace recovery) on its way through the flow: compare type and message.
        val error = (repository.observeSession().first() as DataResult.Failure).error
        assertEquals("decrypt", (error as DataError.Local.Read).cause.message)
        assertTrue(error.cause is IllegalStateException)
    }

    @Test
    fun `storage error while writing becomes Local Write`() = runTest {
        val cause = IllegalStateException("disk full")
        store.failWith = cause

        assertEquals(DataResult.Failure(DataError.Local.Write(cause)), repository.saveSession("t", session))
        assertEquals(DataResult.Failure(DataError.Local.Write(cause)), repository.clearSession())
    }

    @Test
    fun `works again once the storage recovers`() = runTest {
        store.failWith = IllegalStateException("disk")
        assertTrue(repository.observeSession().first() is DataResult.Failure)

        store.failWith = null
        assertEquals(DataResult.Success(Unit), repository.saveSession("t", session))
        assertEquals(DataResult.Success(session), repository.observeSession().first())
    }
}
