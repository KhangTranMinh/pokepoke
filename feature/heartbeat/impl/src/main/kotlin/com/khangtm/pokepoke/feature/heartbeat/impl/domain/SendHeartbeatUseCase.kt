package com.khangtm.pokepoke.feature.heartbeat.impl.domain

import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.common.Clock
import com.khangtm.pokepoke.core.common.toAppResult
import com.khangtm.pokepoke.feature.auth.api.AuthState
import com.khangtm.pokepoke.feature.auth.api.ObserveAuthStateUseCase
import com.khangtm.pokepoke.feature.heartbeat.api.HeartbeatDeviceInfoProvider
import com.khangtm.pokepoke.feature.heartbeat.impl.data.HeartbeatRecord
import com.khangtm.pokepoke.feature.heartbeat.impl.data.HeartbeatRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * Reports this device to the backend when it is due (backend `docs/api.md` §11.2): the last successful heartbeat is at
 * least [HEARTBEAT_INTERVAL_MILLIS] old, or what it reported changed since (signed in / out, language, notification
 * permission), or there was none. Otherwise it does nothing and succeeds. Every trigger just calls this; a failure is
 * returned, never thrown, and nothing is recorded, so the next trigger tries again.
 */
internal fun interface SendHeartbeatUseCase {
    suspend operator fun invoke(): AppResult<Unit>
}

internal class SendHeartbeatUseCaseImpl @Inject constructor(
    private val repository: HeartbeatRepository,
    private val deviceInfo: HeartbeatDeviceInfoProvider,
    private val observeAuthState: ObserveAuthStateUseCase,
    private val clock: Clock,
) : SendHeartbeatUseCase {

    override suspend fun invoke(): AppResult<Unit> {
        val info = deviceInfo.read()
        val authState = observeAuthState().first()
        val userId = ((authState as? AppResult.Success)?.value as? AuthState.LoggedIn)?.session?.userId
        val signature = "$userId|${info.locale}|${info.pushEnabled}"
        val now = clock.nowMillis()

        // An unreadable record counts as "never sent": sending once too often is harmless.
        val last = (repository.getLastSent().toAppResult() as? AppResult.Success)?.value
        if (last != null && last.signature == signature && now - last.sentAtMillis in 0 until HEARTBEAT_INTERVAL_MILLIS) {
            return AppResult.Success(Unit)
        }
        return when (val sent = repository.send(info).toAppResult()) {
            is AppResult.Failure -> sent
            // Failing to remember it only means the next trigger sends again.
            is AppResult.Success -> repository.saveLastSent(HeartbeatRecord(now, signature)).toAppResult()
        }
    }

    internal companion object {
        const val HEARTBEAT_INTERVAL_MILLIS = 15 * 60 * 1000L
    }
}
