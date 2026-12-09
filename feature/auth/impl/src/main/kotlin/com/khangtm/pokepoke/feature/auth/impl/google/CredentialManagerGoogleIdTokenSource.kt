package com.khangtm.pokepoke.feature.auth.impl.google

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

/**
 * [GoogleIdTokenSource] on Credential Manager + Sign in with Google (`filterByAuthorizedAccounts = false`: every account
 * on the device is offered, also one that never signed in to the app). Platform wrapper: it does not throw (a
 * cancelled coroutine still propagates).
 */
internal class CredentialManagerGoogleIdTokenSource(
    private val webClientId: String,
) : GoogleIdTokenSource {

    override suspend fun request(activity: Activity): GoogleIdTokenResult {
        val option = GetGoogleIdOption.Builder()
            .setServerClientId(webClientId)
            .setFilterByAuthorizedAccounts(false)
            .build()
        val request = GetCredentialRequest(listOf(option))
        return try {
            val credential = CredentialManager.create(activity).getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                GoogleIdTokenResult.Token(GoogleIdTokenCredential.createFrom(credential.data).idToken)
            } else {
                GoogleIdTokenResult.Failed
            }
        } catch (e: GetCredentialCancellationException) {
            GoogleIdTokenResult.Cancelled
        } catch (e: NoCredentialException) {
            GoogleIdTokenResult.NoAccount
        } catch (e: GetCredentialException) {
            GoogleIdTokenResult.Failed
        } catch (e: GoogleIdTokenParsingException) {
            GoogleIdTokenResult.Failed
        }
    }
}
