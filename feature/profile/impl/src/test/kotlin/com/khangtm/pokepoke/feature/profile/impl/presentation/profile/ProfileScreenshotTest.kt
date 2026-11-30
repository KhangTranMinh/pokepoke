package com.khangtm.pokepoke.feature.profile.impl.presentation.profile

import androidx.compose.material3.SnackbarHostState
import com.khangtm.pokepoke.core.testing.ScreenshotDevices
import com.khangtm.pokepoke.core.testing.runComposeScreenshotLightDark
import com.khangtm.pokepoke.ui.designsystem.PokeTheme
import java.util.Locale
import java.util.TimeZone
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = ScreenshotDevices.PHONE)
class ProfileScreenshotTest {

    @Before
    fun fixTimeZone() {
        // The sign-in time is formatted in the default zone; pin it so the images do not depend on the machine.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        Locale.setDefault(Locale.US)
    }

    private fun capture(name: String, state: ProfileUiState) = runComposeScreenshotLightDark(name) { dark ->
        PokeTheme(dark) { ProfileScreen(state, onAction = {}, snackbarHostState = SnackbarHostState()) }
    }

    @Test
    fun loading() = capture("profile_loading", ProfileSamples.loading)

    @Test
    fun loggedIn() = capture("profile_logged_in", ProfileSamples.loggedIn)

    @Test
    fun loggedOut() = capture("profile_logged_out", ProfileSamples.loggedOut)

    @Test
    fun languageDialog() = capture("profile_language_dialog", ProfileSamples.languageDialog)

    @Test
    fun logoutDialog() = capture("profile_logout_dialog", ProfileSamples.logoutDialog)
}
