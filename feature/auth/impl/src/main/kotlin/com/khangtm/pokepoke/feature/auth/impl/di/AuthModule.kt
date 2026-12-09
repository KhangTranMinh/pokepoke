package com.khangtm.pokepoke.feature.auth.impl.di

import com.khangtm.pokepoke.core.navigation.EntryProviderInstaller
import com.khangtm.pokepoke.core.navigation.NavigationInterceptor
import com.khangtm.pokepoke.core.network.ApiServiceFactory
import com.khangtm.pokepoke.core.network.AppInterceptors
import com.khangtm.pokepoke.core.network.create
import com.khangtm.pokepoke.feature.auth.api.GetSessionsUseCase
import com.khangtm.pokepoke.feature.auth.api.LogoutUseCase
import com.khangtm.pokepoke.feature.auth.api.ObserveAuthStateUseCase
import com.khangtm.pokepoke.feature.auth.api.RefreshAccountUseCase
import com.khangtm.pokepoke.feature.auth.api.RevokeSessionUseCase
import com.khangtm.pokepoke.feature.auth.api.SessionCleaner
import com.khangtm.pokepoke.feature.auth.api.SessionInitializer
import com.khangtm.pokepoke.feature.auth.impl.data.AuthApi
import com.khangtm.pokepoke.feature.auth.impl.data.AuthRepository
import com.khangtm.pokepoke.feature.auth.impl.data.AuthRepositoryImpl
import com.khangtm.pokepoke.feature.auth.impl.data.Clock
import com.khangtm.pokepoke.feature.auth.impl.data.SystemClock
import com.khangtm.pokepoke.feature.auth.impl.domain.ClearSessionLocallyUseCase
import com.khangtm.pokepoke.feature.auth.impl.domain.ClearSessionLocallyUseCaseImpl
import com.khangtm.pokepoke.feature.auth.impl.domain.GetSessionsUseCaseImpl
import com.khangtm.pokepoke.feature.auth.impl.domain.LoginUseCase
import com.khangtm.pokepoke.feature.auth.impl.domain.LoginUseCaseImpl
import com.khangtm.pokepoke.feature.auth.impl.domain.LogoutUseCaseImpl
import com.khangtm.pokepoke.feature.auth.impl.domain.ObserveAuthStateUseCaseImpl
import com.khangtm.pokepoke.feature.auth.impl.domain.RefreshAccountUseCaseImpl
import com.khangtm.pokepoke.feature.auth.impl.domain.RevokeSessionUseCaseImpl
import com.khangtm.pokepoke.feature.auth.impl.google.CredentialManagerGoogleIdTokenSource
import com.khangtm.pokepoke.feature.auth.impl.google.GoogleIdTokenSource
import com.khangtm.pokepoke.feature.auth.impl.google.GoogleWebClientId
import com.khangtm.pokepoke.feature.auth.impl.navigation.AuthEntryInstaller
import com.khangtm.pokepoke.feature.auth.impl.navigation.AuthInterceptor
import com.khangtm.pokepoke.feature.auth.impl.network.BearerInterceptor
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dagger.multibindings.Multibinds
import javax.inject.Singleton
import okhttp3.Interceptor

@Module
@InstallIn(SingletonComponent::class)
internal abstract class AuthBindingsModule {

    @Binds
    abstract fun bindRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    abstract fun bindClock(impl: SystemClock): Clock

    @Binds
    abstract fun bindLogin(impl: LoginUseCaseImpl): LoginUseCase

    @Binds
    abstract fun bindObserveAuthState(impl: ObserveAuthStateUseCaseImpl): ObserveAuthStateUseCase

    @Binds
    abstract fun bindLogout(impl: LogoutUseCaseImpl): LogoutUseCase

    @Binds
    abstract fun bindRefreshAccount(impl: RefreshAccountUseCaseImpl): RefreshAccountUseCase

    @Binds
    abstract fun bindGetSessions(impl: GetSessionsUseCaseImpl): GetSessionsUseCase

    @Binds
    abstract fun bindRevokeSession(impl: RevokeSessionUseCaseImpl): RevokeSessionUseCase

    @Binds
    abstract fun bindClearSessionLocally(impl: ClearSessionLocallyUseCaseImpl): ClearSessionLocallyUseCase

    /** Empty set so logout works while no module contributes a cleaner (favourite does from T18). */
    @Multibinds
    abstract fun sessionCleaners(): Set<SessionCleaner>

    /** Empty set so login works while no module contributes an initializer (favourite does from T25d). */
    @Multibinds
    abstract fun sessionInitializers(): Set<SessionInitializer>

    @Binds
    @IntoSet
    abstract fun bindInterceptor(impl: AuthInterceptor): NavigationInterceptor

    /** `Authorization: Bearer` + 401 handling on every backend request (T25c). */
    @Binds
    @IntoSet
    @AppInterceptors
    abstract fun bindBearerInterceptor(impl: BearerInterceptor): Interceptor
}

@Module
@InstallIn(SingletonComponent::class)
internal object AuthEntryModule {

    @Provides
    @IntoSet
    fun provideEntryInstaller(): EntryProviderInstaller = AuthEntryInstaller

    @Provides
    @Singleton
    fun provideAuthApi(factory: ApiServiceFactory): AuthApi = factory.create()
}

/** Public so the end-to-end tests can replace it (`@TestInstallIn`) with a fake that does not open the Google sheet. */
@Module
@InstallIn(SingletonComponent::class)
object GoogleIdTokenModule {

    @Provides
    @Singleton
    fun provideGoogleIdTokenSource(@GoogleWebClientId webClientId: String): GoogleIdTokenSource =
        CredentialManagerGoogleIdTokenSource(webClientId)
}
