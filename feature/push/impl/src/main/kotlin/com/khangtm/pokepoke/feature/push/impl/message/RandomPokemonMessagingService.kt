package com.khangtm.pokepoke.feature.push.impl.message

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.khangtm.pokepoke.feature.push.api.PushTopicSubscriber
import com.khangtm.pokepoke.feature.push.impl.notification.RandomPokemonNotifier
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.runBlocking

/**
 * Receives the data-only push (also while the app is open, because there is no `notification` block) and shows it.
 * Only FCM binds to it (`exported=false`). Public only so `:app` tests can start it; everything it uses is internal.
 */
@AndroidEntryPoint
class RandomPokemonMessagingService : FirebaseMessagingService() {

    @Inject lateinit var subscriber: PushTopicSubscriber
    @Inject internal lateinit var notifier: RandomPokemonNotifier

    /** A new token does not change topic membership on the server side, but subscribing again is cheap and idempotent. */
    override fun onNewToken(token: String) {
        subscriber.subscribe()
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val push = RandomPokemonPushParser.parse(message.data) ?: return
        // FCM calls this on a worker thread and expects it to finish before returning, so wait for the (time-limited) image.
        runBlocking { notifier.show(push) }
    }
}
