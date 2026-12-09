package com.khangtm.pokepoke.feature.profile.impl.presentation.sessions

import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.feature.auth.api.DeviceSession
import com.khangtm.pokepoke.ui.common.UiMessage

internal sealed interface SessionsContent {
    data object Loading : SessionsContent
    data class Error(val error: AppError) : SessionsContent
    data object Empty : SessionsContent
    data class Items(val sessions: List<DeviceSession>) : SessionsContent
}

internal data class SessionsUiState(
    val content: SessionsContent = SessionsContent.Loading,
    /** The session the "Sign out?" dialog is asking about; `null` = no dialog. */
    val confirmRevoke: DeviceSession? = null,
    /** The session whose `DELETE` is in flight (its row shows a spinner). */
    val revokingId: String? = null,
    val message: UiMessage? = null,
)
