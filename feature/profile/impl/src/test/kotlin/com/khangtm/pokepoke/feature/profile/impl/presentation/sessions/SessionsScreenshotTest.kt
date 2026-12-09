package com.khangtm.pokepoke.feature.profile.impl.presentation.sessions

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
class SessionsScreenshotTest {

    @Before
    fun fixTimeZone() {
        // The last-active time is formatted in the default zone and locale; pin them so the images do not depend on the machine.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        Locale.setDefault(Locale.US)
    }

    private fun capture(name: String, state: SessionsUiState) = runComposeScreenshotLightDark(name) { dark ->
        PokeTheme(dark) { SessionsScreen(state, onAction = {}, snackbarHostState = SnackbarHostState()) }
    }

    @Test
    fun loading() = capture("sessions_loading", SessionsSamples.loading)

    @Test
    fun items() = capture("sessions_items", SessionsSamples.items)

    @Test
    fun revoking() = capture("sessions_revoking", SessionsSamples.revoking)

    @Test
    fun confirmRevoke() = capture("sessions_confirm_revoke", SessionsSamples.confirmRevoke)

    @Test
    fun error() = capture("sessions_error", SessionsSamples.error)

    @Test
    fun empty() = capture("sessions_empty", SessionsSamples.empty)
}
