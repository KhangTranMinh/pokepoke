package com.khangtm.pokepoke.feature.auth.impl.google

import android.app.Activity
import javax.inject.Qualifier

/**
 * Web client ID of the Google Cloud project of the flavor (`GOOGLE_WEB_CLIENT_ID` in `configs/env/config.toml`).
 * `:app` provides it from `BuildConfig`; it is the `serverClientId` of the Google ID token, so the backend accepts it.
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class GoogleWebClientId

/** Result of asking the device for a Google ID token. Nothing here is thrown: every failure is a case. */
sealed interface GoogleIdTokenResult {
    data class Token(val idToken: String) : GoogleIdTokenResult

    /** The user closed the Google sheet. */
    data object Cancelled : GoogleIdTokenResult

    /** The device has no Google account to choose from. */
    data object NoAccount : GoogleIdTokenResult

    data object Failed : GoogleIdTokenResult
}

/**
 * Gets a Google ID token. Credential Manager shows its sheet from an [Activity], which a ViewModel must not know
 * (docs/design/layers.md), so the login route calls this and gives the result to the ViewModel as an action.
 * Public (the rest of the module is `internal`) so the end-to-end tests of `:app` can replace it with a fake.
 */
interface GoogleIdTokenSource {
    suspend fun request(activity: Activity): GoogleIdTokenResult
}
