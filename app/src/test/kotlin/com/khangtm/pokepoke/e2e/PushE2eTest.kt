package com.khangtm.pokepoke.e2e

import android.Manifest
import android.content.pm.PackageManager
import android.os.Looper
import android.app.NotificationManager
import android.content.Intent
import androidx.compose.ui.test.performClick
import com.google.firebase.messaging.RemoteMessage
import com.khangtm.pokepoke.feature.auth.api.LoginNavKey
import com.khangtm.pokepoke.feature.details.api.DetailsNavKey
import com.khangtm.pokepoke.feature.home.api.HomeNavKey
import com.khangtm.pokepoke.feature.push.api.PushTopicSubscriber
import com.khangtm.pokepoke.feature.push.impl.message.RandomPokemonMessagingService
import com.khangtm.pokepoke.ui.translation.R
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowActivity

/** Push of the random Pokémon (docs/tasks.md T26): service -> notification -> tap -> deeplink, and the permission effect. */
@HiltAndroidTest
class PushE2eTest : E2eTest() {

    @Inject lateinit var subscriber: PushTopicSubscriber

    private val manager get() = context.getSystemService(NotificationManager::class.java)

    private fun receive(vararg data: Pair<String, String>) {
        shadowOf(context as android.app.Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val message = RemoteMessage.Builder("random-pokemon-dev").apply { data.forEach { (k, v) -> addData(k, v) } }.build()
        Robolectric.buildService(RandomPokemonMessagingService::class.java).create().get().onMessageReceived(message)
    }

    private fun pikachuPush() = arrayOf(
        "type" to "random_pokemon",
        "pokemonId" to "25",
        "pokemonName" to "pikachu",
        "imageUrl" to "https://pokepoke-dev.duckdns.org/images/thumb/25.png",
    )

    private fun notificationIntent(): Intent {
        val notification = checkNotNull(shadowOf(manager).allNotifications.singleOrNull()) { "expected one notification" }
        return shadowOf(notification.contentIntent).savedIntent
    }

    @Test
    fun `a random pokemon push shows one notification that opens its Details`() {
        receive(*pikachuPush())

        val intent = notificationIntent()
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(deepLink("pokemon/25"), intent.data.toString())
        val notification = shadowOf(manager).allNotifications.single()
        assertEquals(string(R.string.push_random_pokemon_title), notification.extras.getString("android.title"))
    }

    @Test
    fun `a push of another type or with a bad id shows nothing`() {
        receive("type" to "news", "pokemonId" to "25")
        receive("type" to "random_pokemon", "pokemonId" to "abc")

        assertTrue(shadowOf(manager).allNotifications.isEmpty())
    }

    @Test
    fun `tapping the notification when signed out goes through Login to Details`() {
        markOnboardingSeen()
        receive(*pikachuPush())
        val tap = notificationIntent().apply { setClass(context, com.khangtm.pokepoke.MainActivity::class.java) }

        launch(tap)

        waitForText(string(R.string.auth_continue_with_google))
        assertTrue(backStack().last() is LoginNavKey)
        signIn()
        waitForDetails()
        assertEquals(listOf(HomeNavKey, DetailsNavKey(25)), backStack())
    }

    @Test
    fun `tapping the notification when signed in opens Details at once`() {
        markOnboardingSeen()
        seedSession()
        receive(*pikachuPush())

        launch(notificationIntent().apply { setClass(context, com.khangtm.pokepoke.MainActivity::class.java) })

        waitForDetails()
        assertEquals(listOf(HomeNavKey, DetailsNavKey(25)), backStack())
    }

    @Test
    fun `the service subscribes again on a new token`() {
        val fake = subscriber as FakePushTopicSubscriber

        Robolectric.buildService(RandomPokemonMessagingService::class.java).create().get().onNewToken("token")

        assertEquals(1, fake.subscribeCalls)
    }
}

/** The permission is asked once, after onboarding, only while the navigation bar is visible. */
@HiltAndroidTest
class PushPermissionE2eTest : E2eTest() {

    override val pushPermissionAlreadyAsked: Boolean = false

    private fun permissionAsked(): Boolean = runBlocking(Dispatchers.IO) {
        (keyValueStores.create("push").observeBoolean("permission_asked").first() ?: false)
    }

    /** The permission dialog the activity asked for since the last [answer] (Robolectric records it instead of showing it). */
    private fun pendingRequest(): ShadowActivity.PermissionsRequest? {
        var request: ShadowActivity.PermissionsRequest? = null
        checkNotNull(scenario).onActivity { request = shadowOf(it).lastRequestedPermission }
        return request?.takeIf { Manifest.permission.POST_NOTIFICATIONS in it.requestedPermissions }
    }

    private fun answer(request: ShadowActivity.PermissionsRequest) {
        checkNotNull(scenario).onActivity {
            it.onRequestPermissionsResult(request.requestCode, request.requestedPermissions, intArrayOf(PackageManager.PERMISSION_DENIED))
        }
    }

    @Test
    fun `not asked during onboarding`() {
        launch()
        waitForText(string(R.string.onboarding_page1_title))
        compose.waitForIdle()

        assertNull(pendingRequest())
        assertEquals(false, permissionAsked())
    }

    @Test
    fun `not asked on Login`() {
        launch(deepLink("pokemon/25"))
        waitForText(string(R.string.onboarding_page1_title))
        text(string(R.string.onboarding_skip)).performClick()
        waitForText(string(R.string.auth_continue_with_google))
        compose.waitForIdle()

        assertNull(pendingRequest())
        assertEquals(false, permissionAsked())
    }

    @Test
    fun `asked once on the first Home after onboarding, then remembered`() {
        launch()
        waitForText(string(R.string.onboarding_page1_title))
        text(string(R.string.onboarding_skip)).performClick()
        waitForText("Bulbasaur")
        waitFor("the permission request") { pendingRequest() != null }
        assertEquals(false, permissionAsked())

        answer(checkNotNull(pendingRequest()))
        // The write is a coroutine of the ViewModel that resumes on the main looper: let it run.
        waitFor("the flag") {
            shadowOf(Looper.getMainLooper()).idle()
            permissionAsked()
        }

        // A new launch does not ask again.
        checkNotNull(scenario).close()
        launch()
        waitForText("Bulbasaur")
        compose.waitForIdle()
        assertNull(pendingRequest())
    }
}
