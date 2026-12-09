package com.khangtm.pokepoke.feature.push.impl.notification

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.app.NotificationCompat
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import com.khangtm.pokepoke.core.deeplink.DeepLinkConfig
import com.khangtm.pokepoke.core.deeplink.DeepLinkIntentFactory
import com.khangtm.pokepoke.feature.push.impl.message.RandomPokemonPush
import com.khangtm.pokepoke.ui.translation.R
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class RandomPokemonNotifierTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val manager = app.getSystemService(NotificationManager::class.java)
    private val requestCodes = mutableListOf<Int>()
    private val intentFactory = object : DeepLinkIntentFactory {
        override fun pendingIntent(uri: String, requestCode: Int): PendingIntent {
            requestCodes += requestCode
            return PendingIntent.getActivity(
                app,
                requestCode,
                Intent(Intent.ACTION_VIEW, uri.toUri()),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        }
    }
    private var imageResult: suspend (String) -> Bitmap? = { null }
    private var requestedUrls = mutableListOf<String>()

    private fun kotlinx.coroutines.test.TestScope.notifier() = RandomPokemonNotifier(
        context = app,
        deepLinkConfig = DeepLinkConfig(setOf("pokepoke-dev"), setOf("dev.pokepoke.com")),
        intentFactory = intentFactory,
        imageLoader = { url ->
            requestedUrls += url
            imageResult(url)
        },
        dispatcher = StandardTestDispatcher(testScheduler),
    )

    private fun granted() = shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

    private val posted get() = shadowOf(manager).getNotification(RandomPokemonNotifier.NOTIFICATION_ID)

    @Test
    fun `shows the pokemon with a tap that opens its link`() = runTest {
        granted()

        notifier().show(RandomPokemonPush(25, "pikachu", null))

        val notification = checkNotNull(posted)
        assertEquals(app.getString(R.string.push_random_pokemon_title), notification.extras.getString(NotificationCompat.EXTRA_TITLE))
        assertEquals(
            app.getString(R.string.push_random_pokemon_text, "Pikachu"),
            notification.extras.getCharSequence(NotificationCompat.EXTRA_TEXT).toString(),
        )
        assertEquals(RandomPokemonNotifier.CHANNEL_ID, notification.channelId)
        assertTrue(notification.flags and android.app.Notification.FLAG_AUTO_CANCEL != 0)
        assertEquals("pokepoke-dev://pokemon/25", shadowOf(notification.contentIntent).savedIntent.data.toString())
        assertEquals(listOf(25), requestCodes)
        assertEquals(RandomPokemonNotifier.CHANNEL_ID, manager.getNotificationChannel(RandomPokemonNotifier.CHANNEL_ID).id)
    }

    @Test
    fun `a hyphenated name is formatted like Home and a missing name falls back to the number`() = runTest {
        granted()

        notifier().show(RandomPokemonPush(122, "mr-mime", null))
        assertTrue(posted.extras.getCharSequence(NotificationCompat.EXTRA_TEXT).toString().contains("Mr Mime"))

        notifier().show(RandomPokemonPush(25, "", null))
        assertTrue(posted.extras.getCharSequence(NotificationCompat.EXTRA_TEXT).toString().contains("#0025"))
    }

    @Test
    fun `a new push replaces the old one`() = runTest {
        granted()

        notifier().show(RandomPokemonPush(25, "pikachu", null))
        notifier().show(RandomPokemonPush(4, "charmander", null))

        assertEquals(1, shadowOf(manager).allNotifications.size)
        assertEquals("pokepoke-dev://pokemon/4", shadowOf(posted.contentIntent).savedIntent.data.toString())
    }

    @Test
    fun `the picture is used when it loads`() = runTest {
        granted()
        val bitmap = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        imageResult = { bitmap }

        notifier().show(RandomPokemonPush(25, "pikachu", "https://example.com/25.png"))

        assertEquals(listOf("https://example.com/25.png"), requestedUrls)
        assertNotNull(posted.getLargeIcon())
        assertTrue(posted.extras.containsKey(NotificationCompat.EXTRA_PICTURE))
    }

    @Test
    fun `no picture when it cannot be loaded`() = runTest {
        granted()
        imageResult = { null }

        notifier().show(RandomPokemonPush(25, "pikachu", "https://example.com/25.png"))

        assertNull(posted.getLargeIcon())
    }

    @Test
    fun `a picture that takes too long is dropped after five seconds and the text still shows`() = runTest {
        granted()
        imageResult = { awaitCancellation() }

        notifier().show(RandomPokemonPush(25, "pikachu", "https://example.com/25.png"))

        assertEquals(RandomPokemonNotifier.IMAGE_TIMEOUT_MILLIS, testScheduler.currentTime)
        assertNotNull(posted)
        assertNull(posted.getLargeIcon())
    }

    @Test
    fun `nothing is shown without the notification permission`() = runTest {
        notifier().show(RandomPokemonPush(25, "pikachu", null))

        assertNull(posted)
    }
}
