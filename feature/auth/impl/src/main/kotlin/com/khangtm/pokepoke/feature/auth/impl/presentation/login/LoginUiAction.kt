package com.khangtm.pokepoke.feature.auth.impl.presentation.login

internal sealed interface LoginUiAction {
    /** Also clears the "incorrect credentials" error. */
    data class UsernameChanged(val value: String) : LoginUiAction

    /** Also clears the "incorrect credentials" error. */
    data class PasswordChanged(val value: String) : LoginUiAction

    data object TogglePasswordVisibility : LoginUiAction
    data object Submit : LoginUiAction

    /** Closes the screen without signing in (also the system back). */
    data object Close : LoginUiAction

    data object MessageShown : LoginUiAction
}
