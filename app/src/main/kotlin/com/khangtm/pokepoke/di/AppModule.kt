package com.khangtm.pokepoke.di

import com.khangtm.pokepoke.BuildConfig
import com.khangtm.pokepoke.core.deeplink.DeepLinkConfig
import com.khangtm.pokepoke.core.network.BaseUrl
import com.khangtm.pokepoke.feature.auth.impl.google.GoogleWebClientId
import com.khangtm.pokepoke.feature.push.api.PushConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal object AppModule {

    /** Per flavor, from `configs/env/config.toml` (docs/design/build.md §4b). */
    @Provides
    @BaseUrl
    fun provideBaseUrl(): String = BuildConfig.BASE_URL

    /** Web client ID of the Google Cloud project of the flavor: `serverClientId` of the Google sign-in (T25c). */
    @Provides
    @GoogleWebClientId
    fun provideGoogleWebClientId(): String = BuildConfig.GOOGLE_WEB_CLIENT_ID

    /** Scheme / host per flavor from `configs/env/config.toml` (docs/design/deeplinks.md §1, build.md §4b). */
    @Provides
    fun provideDeepLinkConfig(): DeepLinkConfig =
        DeepLinkConfig(schemes = setOf(BuildConfig.DEEPLINK_SCHEME), hosts = setOf(BuildConfig.DEEPLINK_HOST))

    /** FCM topic of the flavor from `configs/env/config.toml` (backend docs/api.md §10.1). */
    @Provides
    fun providePushConfig(): PushConfig = PushConfig(topic = BuildConfig.PUSH_TOPIC)
}
