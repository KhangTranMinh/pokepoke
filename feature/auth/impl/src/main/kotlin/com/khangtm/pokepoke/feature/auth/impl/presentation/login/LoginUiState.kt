package com.khangtm.pokepoke.feature.auth.impl.presentation.login

import com.khangtm.pokepoke.ui.common.UiMessage

internal data class LoginUiState(
    val username: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isSubmitting: Boolean = false,
    val showInvalidCredentials: Boolean = false,
    val message: UiMessage? = null,
) {
    val canSubmit: Boolean get() = username.isNotBlank() && password.isNotEmpty() && !isSubmitting
}
