package com.khangtm.pokepoke.feature.push.impl.topic

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.khangtm.pokepoke.feature.push.api.PushConfig
import com.khangtm.pokepoke.feature.push.api.PushTopicSubscriber
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Subscribes to the topic of the flavor; FCM queues the request and retries until it succeeds (also offline).
 * Does nothing when Firebase is not initialized (Robolectric does not run `FirebaseInitProvider`), so a test that starts
 * the real `Application` is not broken by it; every real build has `google-services.json`.
 */
internal class FirebasePushTopicSubscriber @Inject constructor(
    @ApplicationContext private val context: Context,
    private val config: PushConfig,
) : PushTopicSubscriber {
    override fun subscribe() {
        if (FirebaseApp.getApps(context).isEmpty()) return
        FirebaseMessaging.getInstance().subscribeToTopic(config.topic)
    }
}
