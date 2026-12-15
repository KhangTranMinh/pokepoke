package com.khangtm.pokepoke.di

import android.content.Context
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.khangtm.pokepoke.BuildConfig
import com.khangtm.pokepoke.feature.heartbeat.api.HeartbeatDeviceInfo
import com.khangtm.pokepoke.feature.heartbeat.api.HeartbeatDeviceInfoProvider
import com.khangtm.pokepoke.network.currentAppLanguage
import com.khangtm.pokepoke.network.deviceNameOf
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

private const val MAX_FIELD_LENGTH = 32

/** Separate from [AppModule] so the end-to-end tests (which replace [AppModule]) keep the real reader. */
@Module
@InstallIn(SingletonComponent::class)
internal object HeartbeatInfoModule {

    @Provides
    fun provideDeviceInfoProvider(@ApplicationContext context: Context): HeartbeatDeviceInfoProvider =
        HeartbeatDeviceInfoProvider {
            HeartbeatDeviceInfo(
                flavor = BuildConfig.FLAVOR,
                appVersion = BuildConfig.VERSION_NAME.take(MAX_FIELD_LENGTH),
                buildNumber = BuildConfig.VERSION_CODE.toLong(),
                osVersion = Build.VERSION.RELEASE.take(MAX_FIELD_LENGTH),
                // Same value as the `X-Device-Name` header.
                deviceModel = deviceNameOf(Build.MANUFACTURER, Build.MODEL),
                locale = currentAppLanguage(),
                pushEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled(),
            )
        }
}
