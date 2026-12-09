package com.khangtm.pokepoke.feature.push.impl.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.khangtm.pokepoke.business.domain.pokemon.PokemonFormat
import com.khangtm.pokepoke.core.common.IoDispatcher
import com.khangtm.pokepoke.core.deeplink.DeepLinkConfig
import com.khangtm.pokepoke.core.deeplink.DeepLinkIntentFactory
import com.khangtm.pokepoke.feature.push.impl.R
import com.khangtm.pokepoke.feature.push.impl.message.RandomPokemonPush
import com.khangtm.pokepoke.feature.push.impl.message.deepLinkUri
import com.khangtm.pokepoke.ui.translation.R as Strings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Loads the picture of a push; null when it cannot be loaded. */
internal fun interface NotificationImageLoader {
    suspend fun load(url: String): Bitmap?
}

/**
 * Builds and posts the notification of a [RandomPokemonPush] (docs/design/screens.md §1.2a): channel
 * [CHANNEL_ID], one fixed id so a new push replaces the old one, a tap opens `pokemon/<id>` through the deep link
 * dispatcher (signed-out users go through Login first, like any deep link).
 */
internal class RandomPokemonNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val deepLinkConfig: DeepLinkConfig,
    private val intentFactory: DeepLinkIntentFactory,
    private val imageLoader: NotificationImageLoader,
    @IoDispatcher private val dispatcher: CoroutineDispatcher,
) {

    suspend fun show(push: RandomPokemonPush) {
        val texts = localizedContext()
        val image = push.imageUrl?.let { url -> withContext(dispatcher) { withTimeoutOrNull(IMAGE_TIMEOUT_MILLIS) { imageLoader.load(url) } } }
        notify(build(texts, push, image))
    }

    private fun build(texts: Context, push: RandomPokemonPush, image: Bitmap?): Notification {
        val name = push.name.takeIf { it.isNotEmpty() }?.let(PokemonFormat::displayName) ?: PokemonFormat.displayId(push.pokemonId)
        val text = texts.getString(Strings.string.push_random_pokemon_text, name)
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.push_ic_notification)
            .setContentTitle(texts.getString(Strings.string.push_random_pokemon_title))
            .setContentText(text)
            .setContentIntent(intentFactory.pendingIntent(push.deepLinkUri(deepLinkConfig), push.pokemonId))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        if (image != null) {
            builder.setLargeIcon(image)
            builder.setStyle(NotificationCompat.BigPictureStyle().bigPicture(image).bigLargeIcon(null as Bitmap?))
        }
        return builder.build()
    }

    // Permission is checked right here: before Android 13 there is none, after it a denied app simply gets no notification.
    @SuppressLint("MissingPermission")
    private fun notify(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(channel(localizedContext()))
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun channel(texts: Context): NotificationChannelCompat =
        NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
            .setName(texts.getString(Strings.string.push_channel_name))
            .setDescription(texts.getString(Strings.string.push_channel_description))
            .build()

    /** A service has no activity, so the per-app language is applied by hand (Android 13+ does it for the whole app). */
    private fun localizedContext(): Context {
        val locales = AppCompatDelegate.getApplicationLocales()
        val first = if (locales.isEmpty) null else locales[0]
        if (first == null) return context
        return context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(first) })
    }

    internal companion object {
        const val CHANNEL_ID = "random_pokemon"
        const val NOTIFICATION_ID = 2601
        const val IMAGE_TIMEOUT_MILLIS = 5_000L
    }
}
