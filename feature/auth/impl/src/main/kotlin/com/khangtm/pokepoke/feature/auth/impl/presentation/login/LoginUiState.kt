package com.khangtm.pokepoke.feature.auth.impl.presentation.login

import com.khangtm.pokepoke.ui.common.UiMessage

internal data class LoginUiState(
    /** From the tap on the Google button until the backend answered (the button shows the loading indicator). */
    val isSubmitting: Boolean = false,
    val message: UiMessage? = null,
)
