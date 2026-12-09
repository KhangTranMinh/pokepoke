package com.khangtm.pokepoke.feature.favourite.impl.di

import com.khangtm.pokepoke.core.deeplink.DeepLinkHandler
import com.khangtm.pokepoke.core.navigation.EntryProviderInstaller
import com.khangtm.pokepoke.core.navigation.TopLevelDestination
import com.khangtm.pokepoke.feature.auth.api.SessionCleaner
import com.khangtm.pokepoke.feature.auth.api.SessionInitializer
import com.khangtm.pokepoke.feature.favourite.impl.domain.FavouriteSessionCleaner
import com.khangtm.pokepoke.feature.favourite.impl.domain.FavouriteSessionInitializer
import com.khangtm.pokepoke.feature.favourite.impl.domain.ObserveFavouriteStateUseCase
import com.khangtm.pokepoke.feature.favourite.impl.domain.ObserveFavouriteStateUseCaseImpl
import com.khangtm.pokepoke.feature.favourite.impl.navigation.FavouriteDeepLinkHandler
import com.khangtm.pokepoke.feature.favourite.impl.navigation.FavouriteEntryInstaller
import com.khangtm.pokepoke.feature.favourite.impl.navigation.FavouriteTopLevelDestination
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
internal abstract class FavouriteBindingsModule {

    @Binds
    abstract fun bindObserveFavouriteState(impl: ObserveFavouriteStateUseCaseImpl): ObserveFavouriteStateUseCase

    @Binds
    @IntoSet
    abstract fun bindSessionCleaner(impl: FavouriteSessionCleaner): SessionCleaner

    @Binds
    @IntoSet
    abstract fun bindSessionInitializer(impl: FavouriteSessionInitializer): SessionInitializer
}

@Module
@InstallIn(SingletonComponent::class)
internal object FavouriteNavigationModule {

    @Provides
    @IntoSet
    fun provideEntryInstaller(): EntryProviderInstaller = FavouriteEntryInstaller

    @Provides
    @IntoSet
    fun provideTopLevelDestination(): TopLevelDestination = FavouriteTopLevelDestination

    @Provides
    @IntoSet
    fun provideDeepLinkHandler(): DeepLinkHandler = FavouriteDeepLinkHandler
}
