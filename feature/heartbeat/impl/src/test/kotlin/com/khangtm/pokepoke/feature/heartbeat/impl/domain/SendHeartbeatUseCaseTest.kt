package com.khangtm.pokepoke.feature.heartbeat.impl.domain

import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.common.Clock
import com.khangtm.pokepoke.core.common.DataError
import com.khangtm.pokepoke.core.common.DataResult
import com.khangtm.pokepoke.feature.auth.api.AuthState
import com.khangtm.pokepoke.feature.auth.api.FakeAuthSession
import com.khangtm.pokepoke.feature.auth.api.Session
import com.khangtm.pokepoke.feature.heartbeat.api.HeartbeatDeviceInfo
import com.khangtm.pokepoke.feature.heartbeat.impl.data.HeartbeatRecord
import com.khangtm.pokepoke.feature.heartbeat.impl.data.HeartbeatRepository
import com.khangtm.pokepoke.feature.heartbeat.impl.data.deviceInfo
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SendHeartbeatUseCaseTest {

    private class FakeRepository : HeartbeatRepository {
        var last: HeartbeatRecord? = null
        var sendResult: DataResult<Unit> = DataResult.Success(Unit)
        var lastReadResult: DataResult<HeartbeatRecord?>? = null
        val sent = mutableListOf<HeartbeatDeviceInfo>()

        override suspend fun getLastSent(): DataResult<HeartbeatRecord?> = lastReadResult ?: DataResult.Success(last)

        override suspend fun send(info: HeartbeatDeviceInfo): DataResult<Unit> {
            sent += info
            return sendResult
        }

        override suspend fun saveLastSent(record: HeartbeatRecord): DataResult<Unit> {
            last = record
            return DataResult.Success(Unit)
        }
    }

    private val repository = FakeRepository()
    private val auth = FakeAuthSession()
    private var now = 10_000_000L
    private var info = deviceInfo()
    private val useCase = SendHeartbeatUseCaseImpl(repository, { info }, auth.observeAuthState, Clock { now })

    private fun login(userId: String = "u1") {
        auth.state.value = AppResult.Success(AuthState.LoggedIn(Session(userId, "a@b.c", "Ash", 1L)))
    }

    private val interval = SendHeartbeatUseCaseImpl.HEARTBEAT_INTERVAL_MILLIS

    @Test
    fun `sends the first time and remembers when`() = runTest {
        assertEquals(AppResult.Success(Unit), useCase())

        assertEquals(1, repository.sent.size)
        assertEquals(10_000_000L, repository.last?.sentAtMillis)
    }

    @Test
    fun `does not send again before 15 minutes`() = runTest {
        useCase()

        now += interval - 1
        assertEquals(AppResult.Success(Unit), useCase())

        assertEquals(1, repository.sent.size)
    }

    @Test
    fun `sends again once 15 minutes passed`() = runTest {
        useCase()

        now += interval
        useCase()

        assertEquals(2, repository.sent.size)
        assertEquals(now, repository.last?.sentAtMillis)
    }

    @Test
    fun `a clock that went back sends again`() = runTest {
        useCase()

        now -= 1
        useCase()

        assertEquals(2, repository.sent.size)
    }

    @Test
    fun `login sends at once even within 15 minutes`() = runTest {
        useCase()

        login()
        now += 1_000
        useCase()

        assertEquals(2, repository.sent.size)
    }

    @Test
    fun `logout sends at once`() = runTest {
        login()
        useCase()

        auth.state.value = AppResult.Success(AuthState.LoggedOut)
        useCase()

        assertEquals(2, repository.sent.size)
    }

    @Test
    fun `another user signing in sends at once`() = runTest {
        login("u1")
        useCase()

        login("u2")
        useCase()

        assertEquals(2, repository.sent.size)
    }

    @Test
    fun `language change sends at once`() = runTest {
        useCase()

        info = deviceInfo(locale = "en")
        useCase()

        assertEquals(listOf("vi", "en"), repository.sent.map { it.locale })
    }

    @Test
    fun `notification permission change sends at once`() = runTest {
        useCase()

        info = deviceInfo(pushEnabled = false)
        useCase()

        assertEquals(listOf(true, false), repository.sent.map { it.pushEnabled })
    }

    @Test
    fun `nothing changed within 15 minutes sends nothing`() = runTest {
        login()
        useCase()

        now += 5 * 60 * 1000
        useCase()
        useCase()

        assertEquals(1, repository.sent.size)
    }

    @Test
    fun `a failed send returns the error, records nothing and is tried again`() = runTest {
        repository.sendResult = DataResult.Failure(DataError.Network.NoConnection)

        assertEquals(AppResult.Failure(AppError.NoConnection), useCase())
        assertEquals(null, repository.last)

        repository.sendResult = DataResult.Success(Unit)
        useCase()

        assertEquals(2, repository.sent.size)
        assertTrue(repository.last != null)
    }

    @Test
    fun `a server error is a failure result`() = runTest {
        repository.sendResult = DataResult.Failure(DataError.Network.Http(503))

        assertEquals(AppResult.Failure(AppError.Server(503)), useCase())
    }

    @Test
    fun `an unreadable record counts as never sent`() = runTest {
        repository.lastReadResult = DataResult.Failure(DataError.Local.Read(IllegalStateException("x")))

        assertEquals(AppResult.Success(Unit), useCase())

        assertEquals(1, repository.sent.size)
    }

    @Test
    fun `an auth error counts as signed out`() = runTest {
        auth.state.value = AppResult.Failure(AppError.Unknown())

        assertEquals(AppResult.Success(Unit), useCase())

        assertEquals(1, repository.sent.size)
    }
}
