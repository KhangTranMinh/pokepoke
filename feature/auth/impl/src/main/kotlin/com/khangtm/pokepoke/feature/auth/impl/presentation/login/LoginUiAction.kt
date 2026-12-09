package com.khangtm.pokepoke.feature.auth.impl.presentation.login

internal sealed interface LoginUiAction {
    /** The "Continue with Google" button. The route then asks the device for a Google ID token (needs an Activity). */
    data object GoogleClicked : LoginUiAction

    /** The route got the token: sign in with it. */
    data class GoogleTokenReceived(val idToken: String) : LoginUiAction

    /** The user closed the Google sheet. */
    data object GoogleCancelled : LoginUiAction

    /** The device has no Google account. */
    data object GoogleNoAccount : LoginUiAction

    /** Credential Manager failed for another reason (or there was no Activity). */
    data object GoogleFailed : LoginUiAction

    /** Closes the screen without signing in (also the system back). */
    data object Close : LoginUiAction

    data object MessageShown : LoginUiAction
}
