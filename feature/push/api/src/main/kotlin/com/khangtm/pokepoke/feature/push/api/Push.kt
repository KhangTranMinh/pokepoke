package com.khangtm.pokepoke.feature.push.api

/**
 * Provided by `:app` from `BuildConfig.PUSH_TOPIC` (per flavor, `configs/env/config.toml`): the FCM topic this build
 * listens to, e.g. `random-pokemon-dev` (backend docs/api.md §10.1).
 */
data class PushConfig(val topic: String)

/** Subscribes this install to the topic of [PushConfig]. `:app` calls it on every start; FCM queues and retries. */
fun interface PushTopicSubscriber {
    fun subscribe()
}
