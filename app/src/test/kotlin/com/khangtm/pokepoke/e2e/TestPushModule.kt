package com.khangtm.pokepoke.e2e

import com.khangtm.pokepoke.feature.push.api.PushTopicSubscriber
import com.khangtm.pokepoke.feature.push.impl.di.PushTopicModule
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

/** Replaces the Firebase subscriber: no test talks to FCM. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [PushTopicModule::class])
internal object TestPushModule {

    @Provides
    @Singleton
    fun provideSubscriber(): FakePushTopicSubscriber = FakePushTopicSubscriber()

    @Provides
    fun provideSubscriberInterface(fake: FakePushTopicSubscriber): PushTopicSubscriber = fake
}

internal class FakePushTopicSubscriber : PushTopicSubscriber {
    var subscribeCalls = 0
        private set

    override fun subscribe() {
        subscribeCalls++
    }
}
