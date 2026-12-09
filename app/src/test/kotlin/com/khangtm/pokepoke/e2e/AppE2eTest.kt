package com.khangtm.pokepoke.e2e

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import com.khangtm.pokepoke.feature.auth.api.LoginNavKey
import com.khangtm.pokepoke.feature.details.api.DetailsNavKey
import com.khangtm.pokepoke.feature.favourite.api.FavouriteNavKey
import com.khangtm.pokepoke.feature.home.api.HomeNavKey
import com.khangtm.pokepoke.feature.onboarding.api.OnboardingNavKey
import com.khangtm.pokepoke.feature.profile.api.ProfileNavKey
import com.khangtm.pokepoke.ui.translation.R
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Whole-app scenarios of docs/tasks.md T22 and docs/design/deeplinks.md §3. */
@HiltAndroidTest
class AppE2eTest : E2eTest() {

    private val pikachuDetails = listOf(HomeNavKey, DetailsNavKey(25))

    @Test
    fun `first launch shows onboarding then Home with the list`() {
        launch()

        waitForText(string(R.string.onboarding_page1_title))
        text(string(R.string.onboarding_next)).performClick()
        waitForText(string(R.string.onboarding_page2_title))
        text(string(R.string.onboarding_next)).performClick()
        waitForText(string(R.string.onboarding_page3_title))
        text(string(R.string.onboarding_get_started)).performClick()

        waitForText("Bulbasaur")
        text("Ivysaur")
        text("Venusaur")
        assertEquals(listOf(HomeNavKey), backStack())
        assertTrue(requests.any { it.startsWith("/v1/pokemon?") })
    }

    @Test
    fun `searching with a typo shows the backend results as a grid`() {
        markOnboardingSeen()
        launch()
        waitForText("Bulbasaur")

        compose.onNode(hasSetTextAction()).performTextInput("pikahcu")
        compose.onNode(hasSetTextAction()).performImeAction()

        waitForText("Pikachu")
        text("Pikachu Phd")
        text("Pikachu Gmax")
        assertTrue(requests.any { it.startsWith("/v1/pokemon/search?q=pikahcu") })
        assertEquals(listOf(HomeNavKey), backStack())
    }

    @Test
    fun `tapping an item while signed out goes to Login then Details`() {
        markOnboardingSeen()
        launch()
        waitForText("Bulbasaur")

        text("Bulbasaur").performClick()
        waitForText(string(R.string.auth_continue_with_google))
        assertTrue(backStack().last() is LoginNavKey)

        signIn()

        waitForDetails()
        assertEquals(listOf(HomeNavKey, DetailsNavKey(1)), backStack())
        assertTrue("/v1/pokemon/1" in requests)
    }

    @Test
    fun `deeplink to a pokemon on first launch goes through onboarding and login to Details`() {
        launch(deepLink("pokemon/25"))

        waitForText(string(R.string.onboarding_page1_title))
        assertTrue(backStack().single() is OnboardingNavKey)
        text(string(R.string.onboarding_skip)).performClick()

        waitForText(string(R.string.auth_continue_with_google))
        assertTrue(backStack().last() is LoginNavKey)
        signIn()

        waitForDetails()
        assertEquals(pikachuDetails, backStack())
        assertTrue("/v1/pokemon/25" in requests)
        // The merged detail is a single request: no species / evolution-chain calls.
        assertTrue(requests.none { it.contains("species") || it.contains("evolution") })

        // Back from Details lands on Home.
        checkNotNull(scenario).onActivity { it.onBackPressedDispatcher.onBackPressed() }
        waitForText("Bulbasaur")
        assertEquals(listOf(HomeNavKey), backStack())
    }

    @Test
    fun `app link opens the same Details as the custom scheme`() {
        markOnboardingSeen()
        seedSession()
        launch(appLink("pokemon/25"))

        waitForDetails()
        assertEquals(pikachuDetails, backStack())
    }

    @Test
    fun `favourite deeplink while signed out shows the Favourite tab with a sign in button`() {
        markOnboardingSeen()
        launch(deepLink("favourite"))

        waitForText(string(R.string.favourite_login_title))
        text(string(R.string.favourite_login_action))
        assertEquals(listOf(FavouriteNavKey), backStack())
    }

    @Test
    fun `an unknown deeplink on cold start falls back to Home`() {
        markOnboardingSeen()
        launch(deepLink("unknown"))

        waitForText("Bulbasaur")
        assertEquals(listOf(HomeNavKey), backStack())
    }

    @Test
    fun `logout removes the favourites from the device`() {
        markOnboardingSeen()
        seedSession()
        launch(deepLink("pokemon/25"))
        waitForDetails()

        description(string(R.string.details_add_favourite)).performClick()
        waitForDescription(string(R.string.details_remove_favourite))

        tab(R.string.favourite_tab).performClick()
        waitForText("Pikachu")
        assertEquals(listOf(FavouriteNavKey), backStack())

        tab(R.string.profile_tab).performClick()
        waitForText(string(R.string.profile_language)) // the Me list is up; "Sign out" may be below the fold
        scrollToText(string(R.string.profile_logout)).performClick()
        // The confirm dialog repeats the label; the dialog button is the last one.
        waitForText(string(R.string.profile_logout_confirm_title))
        compose.onNode(hasText(string(R.string.profile_logout)) and hasAnyAncestor(isDialog())).performClick()
        waitForText(string(R.string.profile_login_title))
        waitForLogoutToFinish()

        tab(R.string.favourite_tab).performClick()
        waitForText(string(R.string.favourite_login_title))

        // The server keeps the favourites (the device only cleared its cache): signing in again brings Pikachu back.
        assertEquals(listOf(25), backend.favouriteIds)
        text(string(R.string.favourite_login_action)).performClick()
        signIn()
        waitForText("Pikachu")
    }

    @Test
    fun `signing in brings the favourites of the server to the Favourite tab`() {
        backend.favouriteIds += 25
        markOnboardingSeen()
        launch(deepLink("favourite"))
        waitForText(string(R.string.favourite_login_title))
        assertTrue(backend.calls.none { it.contains("/v1/me/") })

        text(string(R.string.favourite_login_action)).performClick()
        signIn()

        waitForText("Pikachu")
        assertTrue("GET /v1/me/favourites" in backend.calls)
        assertEquals(listOf(FavouriteNavKey), backStack())
    }

    @Test
    fun `adding a favourite in Details is sent to the server and shows in the Favourite tab`() {
        markOnboardingSeen()
        seedSession()
        launch(deepLink("pokemon/25"))
        waitForDetails()

        description(string(R.string.details_add_favourite)).performClick()
        waitForDescription(string(R.string.details_remove_favourite))

        // The heart changes at once (optimistic); the request follows.
        waitFor("the PUT") { "PUT /v1/me/favourites/25" in backend.calls }
        assertEquals(listOf(25), backend.favouriteIds)
        tab(R.string.favourite_tab).performClick()
        waitForText("Pikachu")
    }

    @Test
    fun `removing a favourite in the Favourite tab is sent to the server`() {
        backend.favouriteIds += 25
        markOnboardingSeen()
        seedSession()
        launch(deepLink("favourite"))
        waitForText("Pikachu")

        description(string(R.string.favourite_remove)).performClick()

        waitForText(string(R.string.favourite_removed, "Pikachu"))
        waitFor("the DELETE") { "DELETE /v1/me/favourites/25" in backend.calls }
        assertEquals(emptyList<Int>(), backend.favouriteIds)
    }

    @Test
    fun `changing the language keeps the back stack`() {
        markOnboardingSeen()
        seedSession()
        launch(deepLink("pokemon/25"))
        waitForDetails()

        setAppLocales("vi")
        applyLanguageLikeTheSystem("vi")

        // The activity is recreated with Vietnamese resources; the stack lives in the retained component.
        waitForText(viString(R.string.home_tab))
        assertEquals(pikachuDetails, backStack())
    }

    @Test
    fun `picking a language in Me switches the texts and keeps the screen`() {
        markOnboardingSeen()
        launch(deepLink("me"))
        waitForText(string(R.string.profile_login_title))

        text(string(R.string.profile_language)).performClick()
        text(string(R.string.profile_language_vi)).performClick()
        applyLanguageLikeTheSystem("vi")

        waitForText(viString(R.string.profile_login_title))
        assertEquals(listOf(ProfileNavKey), backStack())
    }
}
