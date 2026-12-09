package com.khangtm.pokepoke.feature.main.impl.di

import com.khangtm.pokepoke.feature.main.api.ShellEffect
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds

/** Empty set so the app builds when no feature contributes; features add effects with `@IntoSet`. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class MainModule {

    @Multibinds
    abstract fun shellEffects(): Set<ShellEffect>
}
