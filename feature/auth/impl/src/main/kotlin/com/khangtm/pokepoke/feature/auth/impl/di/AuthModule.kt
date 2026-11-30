package com.khangtm.pokepoke.feature.auth.impl.di

import com.khangtm.pokepoke.core.navigation.EntryProviderInstaller
import com.khangtm.pokepoke.core.navigation.NavigationInterceptor
import com.khangtm.pokepoke.feature.auth.api.LogoutUseCase
import com.khangtm.pokepoke.feature.auth.api.ObserveAuthStateUseCase
import com.khangtm.pokepoke.feature.auth.api.SessionCleaner
import com.khangtm.pokepoke.feature.auth.impl.data.AuthRepository
import com.khangtm.pokepoke.feature.auth.impl.data.AuthRepositoryImpl
import com.khangtm.pokepoke.feature.auth.impl.domain.Clock
import com.khangtm.pokepoke.feature.auth.impl.domain.LoginUseCase
import com.khangtm.pokepoke.feature.auth.impl.domain.LoginUseCaseImpl
import com.khangtm.pokepoke.feature.auth.impl.domain.LogoutUseCaseImpl
import com.khangtm.pokepoke.feature.auth.impl.domain.ObserveAuthStateUseCaseImpl
import com.khangtm.pokepoke.feature.auth.impl.domain.SystemClock
import com.khangtm.pokepoke.feature.auth.impl.domain.TokenGenerator
import com.khangtm.pokepoke.feature.auth.impl.domain.TokenGeneratorImpl
import com.khangtm.pokepoke.feature.auth.impl.navigation.AuthEntryInstaller
import com.khangtm.pokepoke.feature.auth.impl.navigation.AuthInterceptor
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dagger.multibindings.Multibinds

@Module
@InstallIn(SingletonComponent::class)
internal abstract class AuthBindingsModule {

    @Binds
    abstract fun bindRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    abstract fun bindTokenGenerator(impl: TokenGeneratorImpl): TokenGenerator

    @Binds
    abstract fun bindClock(impl: SystemClock): Clock

    @Binds
    abstract fun bindLogin(impl: LoginUseCaseImpl): LoginUseCase

    @Binds
    abstract fun bindObserveAuthState(impl: ObserveAuthStateUseCaseImpl): ObserveAuthStateUseCase

    @Binds
    abstract fun bindLogout(impl: LogoutUseCaseImpl): LogoutUseCase

    /** Empty set so logout works while no module contributes a cleaner (favourite does from T18). */
    @Multibinds
    abstract fun sessionCleaners(): Set<SessionCleaner>

    @Binds
    @IntoSet
    abstract fun bindInterceptor(impl: AuthInterceptor): NavigationInterceptor
}

@Module
@InstallIn(SingletonComponent::class)
internal object AuthEntryModule {

    @Provides
    @IntoSet
    fun provideEntryInstaller(): EntryProviderInstaller = AuthEntryInstaller
}
