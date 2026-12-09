package com.khangtm.pokepoke.feature.push.impl.domain

import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.common.toAppResult
import com.khangtm.pokepoke.feature.push.impl.data.PushPermissionRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * Whether to show the system notification-permission dialog now: only while the navigation bar is visible (onboarding and
 * Login are over), the permission is not granted, and it was never asked before. A read error means "do not ask".
 */
internal fun interface ShouldRequestNotificationPermissionUseCase {
    suspend operator fun invoke(isNavigationBarVisible: Boolean, isGranted: Boolean): AppResult<Boolean>
}

/** Remembers that the dialog was shown (the user answered, either way), so it never comes again. */
internal fun interface MarkNotificationPermissionAskedUseCase {
    suspend operator fun invoke(): AppResult<Unit>
}

internal class ShouldRequestNotificationPermissionUseCaseImpl @Inject constructor(
    private val repository: PushPermissionRepository,
) : ShouldRequestNotificationPermissionUseCase {
    override suspend fun invoke(isNavigationBarVisible: Boolean, isGranted: Boolean): AppResult<Boolean> {
        if (!isNavigationBarVisible || isGranted) return AppResult.Success(false)
        return when (val asked = repository.observeAsked().first().toAppResult()) {
            is AppResult.Success -> AppResult.Success(!asked.value)
            is AppResult.Failure -> asked
        }
    }
}

internal class MarkNotificationPermissionAskedUseCaseImpl @Inject constructor(
    private val repository: PushPermissionRepository,
) : MarkNotificationPermissionAskedUseCase {
    override suspend fun invoke(): AppResult<Unit> = repository.markAsked().toAppResult()
}
