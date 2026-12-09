package com.khangtm.pokepoke.feature.profile.impl.presentation.profile

import com.khangtm.pokepoke.feature.profile.impl.domain.AppLanguage

internal sealed interface ProfileUiAction {
    data object Login : ProfileUiAction
    data object OpenSessions : ProfileUiAction
    data object OpenLanguagePicker : ProfileUiAction
    data class SelectLanguage(val language: AppLanguage) : ProfileUiAction
    data object DismissLanguagePicker : ProfileUiAction
    data object Logout : ProfileUiAction
    data object ConfirmLogout : ProfileUiAction
    data object DismissLogout : ProfileUiAction
    data object MessageShown : ProfileUiAction
}
