package com.khangtm.pokepoke.feature.profile.impl.presentation.sessions

import com.khangtm.pokepoke.feature.auth.api.DeviceSession

internal sealed interface SessionsUiAction {
    data object Back : SessionsUiAction
    data object Retry : SessionsUiAction
    data class Revoke(val session: DeviceSession) : SessionsUiAction
    data object ConfirmRevoke : SessionsUiAction
    data object DismissRevoke : SessionsUiAction
    data object MessageShown : SessionsUiAction
}
