package com.khangtm.pokepoke.e2e

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.onNodeWithText
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import androidx.navigation3.runtime.NavKey
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import com.khangtm.pokepoke.BuildConfig
import com.khangtm.pokepoke.MainActivity
import com.khangtm.pokepoke.core.securestorage.api.SecureStorageFactory
import com.khangtm.pokepoke.core.storage.api.KeyValueStoreFactory
import com.khangtm.pokepoke.createImageLoader
import com.khangtm.pokepoke.ui.translation.R
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltTestApplication
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowNetworkCapabilities

/**
 * Base of the end-to-end tests of `:app` (docs/tasks.md T22): the real [MainActivity] with every Hilt module of the
 * app, running on Robolectric. Only the network is replaced ([PokeApiServerRule] for `@BaseUrl`, a failing client for
 * images). Storage, Room, DataStore, Tink and navigation are the production ones.
 */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class E2eTest {

    private val server = PokeApiServerRule()
    private val hilt = HiltAndroidRule(this)
    protected val compose: ComposeTestRule = createEmptyComposeRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(server).around(hilt).around(compose)

    @Inject lateinit var keyValueStores: KeyValueStoreFactory
    @Inject lateinit var secureStores: SecureStorageFactory

    protected val context: Context get() = ApplicationProvider.getApplicationContext()
    protected var scenario: ActivityScenario<MainActivity>? = null
    protected val requests: List<String> get() = server.requests

    @Before
    fun setUpApp() {
        hilt.inject()
        setAppLocales("")
        goOnline()
        // Images never reach the network: every request fails at once with a 404.
        SingletonImageLoader.setUnsafe(createImageLoader(context, imageClient))
    }

    @After
    fun closeApp() {
        scenario?.close()
        setAppLocales("")
        SingletonImageLoader.reset()
    }

    /** The language setting is a process-wide singleton in AppCompat: put it back so tests stay independent. */
    protected fun setAppLocales(tags: String) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tags))
        }
    }

    /**
     * On a device the system applies the new app language to the configuration and recreates the activity (no
     * `configChanges` for locale); Robolectric does neither, so do both here. The back stack lives in the
     * activity-retained component and must survive.
     */
    protected fun applyLanguageLikeTheSystem(tag: String) {
        RuntimeEnvironment.setQualifiers("+$tag")
        checkNotNull(scenario).recreate()
    }

    /** A string of the Vietnamese resources, whatever the current app language is. */
    protected fun viString(id: Int): String {
        val configuration = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag("vi")) }
        return context.createConfigurationContext(configuration).getString(id)
    }

    /** The Details screen is up once its favourite button shows (the sections are below the fold on a small screen). */
    protected fun waitForDetails() = waitForDescription(string(R.string.details_add_favourite))

    /** Robolectric's default network is not validated, so the app would think it is offline. */
    private fun goOnline() {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val capabilities = ShadowNetworkCapabilities.newInstance().apply {
            shadowOf(this).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            shadowOf(this).addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }
        shadowOf(manager).setNetworkCapabilities(manager.activeNetwork, capabilities)
    }

    /** Opens the app like the launcher (no [uri]) or like a deeplink / push (cold start). */
    protected fun launch(uri: String? = null) {
        val intent = Intent(context, MainActivity::class.java).apply { uri?.let { data = it.toUri() } }
        scenario = ActivityScenario.launch(intent)
    }

    /** `<scheme>://<path>` with the scheme of the flavor under test (`pokepoke-dev` for devDebug). */
    protected fun deepLink(path: String): String = "${BuildConfig.DEEPLINK_SCHEME}://$path"

    protected fun appLink(path: String): String = "https://${BuildConfig.DEEPLINK_HOST}/$path"

    protected fun string(id: Int, vararg args: Any): String = context.getString(id, *args)

    /** The back stack of the running activity, bottom first. */
    protected fun backStack(): List<NavKey> {
        var stack: List<NavKey> = emptyList()
        checkNotNull(scenario).onActivity { stack = it.navigator.backStack.toList() }
        return stack
    }

    protected fun markOnboardingSeen() = runBlocking {
        keyValueStores.create("onboarding").putBoolean("completed", true)
    }

    protected fun seedSession(username: String = "admin") = runBlocking {
        secureStores.create("auth").apply {
            put("token", "test-token")
            put("logged_in_at", "1700000000000")
            put("username", username)
        }
    }

    protected fun waitForText(text: String, timeoutMillis: Long = TIMEOUT) =
        waitFor("text \"$text\"", timeoutMillis) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    protected fun waitForDescription(text: String, timeoutMillis: Long = TIMEOUT) =
        waitFor("description \"$text\"", timeoutMillis) {
            compose.onAllNodesWithContentDescription(text).fetchSemanticsNodes().isNotEmpty()
        }

    /** Fails with the semantics tree and the requests so far, which is what is needed to see why a screen did not show. */
    private fun waitFor(what: String, timeoutMillis: Long, condition: () -> Boolean) {
        try {
            compose.waitUntil(timeoutMillis, condition)
        } catch (e: ComposeTimeoutException) {
            val tree = runCatching { compose.onRoot().printToString(maxDepth = 12) }.getOrDefault("<no root>")
            throw AssertionError("Waited for $what. Requests: $requests. Back stack: ${backStack()}\n$tree", e)
        }
    }

    protected fun text(text: String): SemanticsNodeInteraction = compose.onNodeWithText(text)

    protected fun firstText(text: String): SemanticsNodeInteraction = compose.onAllNodesWithText(text).onFirst()

    protected fun description(text: String): SemanticsNodeInteraction = compose.onNodeWithContentDescription(text)

    protected fun tab(labelRes: Int): SemanticsNodeInteraction = text(string(labelRes))

    protected fun signIn() {
        waitForText(string(R.string.auth_username))
        text(string(R.string.auth_username)).performTextInput("admin")
        text(string(R.string.auth_password)).performTextInput("admin")
        compose.onAllNodesWithText(string(R.string.auth_sign_in)).onLast().performClick()
    }

    protected companion object {
        const val TIMEOUT = 15_000L

        private val imageClient: OkHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(404)
                    .message("offline in tests")
                    .body("".toResponseBody())
                    .build()
            }
            .build()
    }
}
