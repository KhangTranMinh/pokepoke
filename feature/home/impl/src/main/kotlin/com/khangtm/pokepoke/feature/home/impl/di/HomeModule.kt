package com.khangtm.pokepoke.feature.home.impl.di

import com.khangtm.pokepoke.core.deeplink.DeepLinkHandler
import com.khangtm.pokepoke.core.navigation.EntryProviderInstaller
import com.khangtm.pokepoke.core.navigation.TopLevelDestination
import com.khangtm.pokepoke.feature.home.impl.navigation.HomeDeepLinkHandler
import com.khangtm.pokepoke.feature.home.impl.navigation.HomeEntryInstaller
import com.khangtm.pokepoke.feature.home.impl.navigation.HomeTopLevelDestination
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
internal object HomeModule {

    @Provides
    @IntoSet
    fun provideEntryInstaller(): EntryProviderInstaller = HomeEntryInstaller

    @Provides
    @IntoSet
    fun provideTopLevelDestination(): TopLevelDestination = HomeTopLevelDestination

    @Provides
    @IntoSet
    fun provideDeepLinkHandler(): DeepLinkHandler = HomeDeepLinkHandler
}
