package com.khangtm.pokepoke.di

import android.content.Context
import com.khangtm.pokepoke.BuildConfig
import com.khangtm.pokepoke.core.common.CrashReporter
import com.khangtm.pokepoke.crash.FirebaseCrashReporter
import com.khangtm.pokepoke.crash.NoOpCrashReporter
import com.khangtm.pokepoke.crash.crashCollectionEnabled
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Separate from [AppModule] so the end-to-end tests (which replace [AppModule]) still get a [CrashReporter]. */
@Module
@InstallIn(SingletonComponent::class)
internal object CrashModule {

    /** Firebase only when `CRASHLYTICS_ENABLED` (configs/env/config.toml) is true and the build is not debug (T28). */
    @Provides
    @Singleton
    fun provideCrashReporter(@ApplicationContext context: Context): CrashReporter =
        provideCrashReporter(context, BuildConfig.CRASHLYTICS_ENABLED, BuildConfig.DEBUG)

    fun provideCrashReporter(context: Context, flavorFlag: Boolean, isDebugBuild: Boolean): CrashReporter =
        if (crashCollectionEnabled(flavorFlag, isDebugBuild)) FirebaseCrashReporter(context) else NoOpCrashReporter
}
