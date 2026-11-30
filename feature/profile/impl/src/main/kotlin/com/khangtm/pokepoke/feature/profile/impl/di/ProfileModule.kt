package com.khangtm.pokepoke.feature.profile.impl.di

import com.khangtm.pokepoke.core.deeplink.DeepLinkHandler
import com.khangtm.pokepoke.core.navigation.EntryProviderInstaller
import com.khangtm.pokepoke.core.navigation.TopLevelDestination
import com.khangtm.pokepoke.feature.profile.impl.domain.AppLocaleController
import com.khangtm.pokepoke.feature.profile.impl.domain.GetAppLanguageUseCase
import com.khangtm.pokepoke.feature.profile.impl.domain.GetAppLanguageUseCaseImpl
import com.khangtm.pokepoke.feature.profile.impl.domain.GetAppVersionUseCase
import com.khangtm.pokepoke.feature.profile.impl.domain.GetAppVersionUseCaseImpl
import com.khangtm.pokepoke.feature.profile.impl.domain.SetAppLanguageUseCase
import com.khangtm.pokepoke.feature.profile.impl.domain.SetAppLanguageUseCaseImpl
import com.khangtm.pokepoke.feature.profile.impl.locale.AppCompatLocaleController
import com.khangtm.pokepoke.feature.profile.impl.navigation.ProfileDeepLinkHandler
import com.khangtm.pokepoke.feature.profile.impl.navigation.ProfileEntryInstaller
import com.khangtm.pokepoke.feature.profile.impl.navigation.ProfileTopLevelDestination
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
internal abstract class ProfileBindingsModule {

    @Binds
    abstract fun bindLocaleController(impl: AppCompatLocaleController): AppLocaleController

    @Binds
    abstract fun bindGetAppLanguage(impl: GetAppLanguageUseCaseImpl): GetAppLanguageUseCase

    @Binds
    abstract fun bindSetAppLanguage(impl: SetAppLanguageUseCaseImpl): SetAppLanguageUseCase

    @Binds
    abstract fun bindGetAppVersion(impl: GetAppVersionUseCaseImpl): GetAppVersionUseCase
}

@Module
@InstallIn(SingletonComponent::class)
internal object ProfileNavigationModule {

    @Provides
    @IntoSet
    fun provideEntryInstaller(): EntryProviderInstaller = ProfileEntryInstaller

    @Provides
    @IntoSet
    fun provideTopLevelDestination(): TopLevelDestination = ProfileTopLevelDestination

    @Provides
    @IntoSet
    fun provideDeepLinkHandler(): DeepLinkHandler = ProfileDeepLinkHandler
}
