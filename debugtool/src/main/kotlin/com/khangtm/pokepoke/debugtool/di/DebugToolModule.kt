package com.khangtm.pokepoke.debugtool.di

import com.khangtm.pokepoke.core.network.AppInterceptors
import com.khangtm.pokepoke.core.securestorage.api.SecureStorageFactory
import com.khangtm.pokepoke.core.storage.api.KeyValueStoreFactory
import com.khangtm.pokepoke.debugtool.network.DebugNetworkInterceptor
import dagger.Binds
import dagger.Module
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import okhttp3.Interceptor

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DebugToolModule {

    @Binds
    @IntoSet
    @AppInterceptors
    abstract fun bindNetworkInterceptor(impl: DebugNetworkInterceptor): Interceptor
}

/** For [com.khangtm.pokepoke.debugtool.overlay.DebugToolInitializer], which runs before any Hilt component injects it. */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface DebugToolEntryPoint {
    fun keyValueStoreFactory(): KeyValueStoreFactory
}
