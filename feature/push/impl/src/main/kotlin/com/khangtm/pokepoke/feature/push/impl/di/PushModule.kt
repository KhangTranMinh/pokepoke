package com.khangtm.pokepoke.feature.push.impl.di

import com.khangtm.pokepoke.feature.main.api.ShellEffect
import com.khangtm.pokepoke.feature.push.api.PushTopicSubscriber
import com.khangtm.pokepoke.feature.push.impl.data.PushPermissionRepository
import com.khangtm.pokepoke.feature.push.impl.data.PushPermissionRepositoryImpl
import com.khangtm.pokepoke.feature.push.impl.domain.MarkNotificationPermissionAskedUseCase
import com.khangtm.pokepoke.feature.push.impl.domain.MarkNotificationPermissionAskedUseCaseImpl
import com.khangtm.pokepoke.feature.push.impl.domain.ShouldRequestNotificationPermissionUseCase
import com.khangtm.pokepoke.feature.push.impl.domain.ShouldRequestNotificationPermissionUseCaseImpl
import com.khangtm.pokepoke.feature.push.impl.notification.CoilNotificationImageLoader
import com.khangtm.pokepoke.feature.push.impl.notification.NotificationImageLoader
import com.khangtm.pokepoke.feature.push.impl.permission.PushPermissionShellEffect
import com.khangtm.pokepoke.feature.push.impl.topic.FirebasePushTopicSubscriber
import com.khangtm.pokepoke.feature.push.api.PushConfig
import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
internal abstract class PushBindingsModule {

    @Binds
    abstract fun bindImageLoader(impl: CoilNotificationImageLoader): NotificationImageLoader

    @Binds
    abstract fun bindRepository(impl: PushPermissionRepositoryImpl): PushPermissionRepository

    @Binds
    abstract fun bindShouldRequest(impl: ShouldRequestNotificationPermissionUseCaseImpl): ShouldRequestNotificationPermissionUseCase

    @Binds
    abstract fun bindMarkAsked(impl: MarkNotificationPermissionAskedUseCaseImpl): MarkNotificationPermissionAskedUseCase
}

@Module
@InstallIn(SingletonComponent::class)
internal object PushEffectModule {

    @Provides
    @IntoSet
    fun provideShellEffect(): ShellEffect = PushPermissionShellEffect
}

/**
 * Own module, and public, so `:app` tests replace only the Firebase call (`@TestInstallIn(replaces = [PushTopicModule::class])`)
 * and keep the rest of the feature. The implementation stays internal: only this function creates it.
 */
@Module
@InstallIn(SingletonComponent::class)
object PushTopicModule {

    @Provides
    fun provideSubscriber(@ApplicationContext context: Context, config: PushConfig): PushTopicSubscriber =
        FirebasePushTopicSubscriber(context, config)
}
