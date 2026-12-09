package com.khangtm.pokepoke.feature.push.impl.topic

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.khangtm.pokepoke.feature.push.api.PushConfig
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FirebasePushTopicSubscriberTest {

    @Test
    fun `subscribing without an initialized Firebase does nothing and does not throw`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        FirebasePushTopicSubscriber(context, PushConfig("random-pokemon-dev")).subscribe()
    }
}
