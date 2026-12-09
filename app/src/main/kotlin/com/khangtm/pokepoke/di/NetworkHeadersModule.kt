package com.khangtm.pokepoke.di

import android.os.Build
import com.khangtm.pokepoke.core.network.AppInterceptors
import com.khangtm.pokepoke.network.ClientHeadersInterceptor
import com.khangtm.pokepoke.network.currentAppLanguage
import com.khangtm.pokepoke.network.deviceNameOf
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import okhttp3.Interceptor

/** Separate from [AppModule] so the end-to-end tests (which replace [AppModule]) still send these headers. */
@Module
@InstallIn(SingletonComponent::class)
internal object NetworkHeadersModule {

    /** `Accept-Language` + `X-Device-Name` on every request (T25a). */
    @Provides
    @IntoSet
    @AppInterceptors
    fun provideClientHeadersInterceptor(): Interceptor =
        ClientHeadersInterceptor(::currentAppLanguage, deviceNameOf(Build.MANUFACTURER, Build.MODEL))
}
