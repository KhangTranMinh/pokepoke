package com.khangtm.pokepoke.feature.profile.impl.presentation.profile

import com.khangtm.pokepoke.feature.auth.api.AuthState
import com.khangtm.pokepoke.feature.profile.impl.domain.AppLanguage
import com.khangtm.pokepoke.ui.common.UiMessage

internal data class ProfileUiState(
    /** `null` while the sign-in state is loading. */
    val auth: AuthState? = null,
    val language: AppLanguage = AppLanguage.SYSTEM,
    /** For example `1.0.0 (1)`; empty when unknown. */
    val appVersion: String = "",
    val showLanguagePicker: Boolean = false,
    val showLogoutConfirm: Boolean = false,
    val message: UiMessage? = null,
)
