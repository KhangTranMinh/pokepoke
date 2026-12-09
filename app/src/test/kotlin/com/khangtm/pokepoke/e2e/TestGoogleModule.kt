package com.khangtm.pokepoke.e2e

import android.app.Activity
import com.khangtm.pokepoke.feature.auth.impl.di.GoogleIdTokenModule
import com.khangtm.pokepoke.feature.auth.impl.google.GoogleIdTokenResult
import com.khangtm.pokepoke.feature.auth.impl.google.GoogleIdTokenSource
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn

/** Credential Manager cannot run on Robolectric: the end-to-end tests get a Google ID token at once, without the Google sheet. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [GoogleIdTokenModule::class])
internal object TestGoogleModule {

    @Provides
    fun provideGoogleIdTokenSource(): GoogleIdTokenSource = object : GoogleIdTokenSource {
        override suspend fun request(activity: Activity): GoogleIdTokenResult = GoogleIdTokenResult.Token("fake-google-id-token")
    }
}
