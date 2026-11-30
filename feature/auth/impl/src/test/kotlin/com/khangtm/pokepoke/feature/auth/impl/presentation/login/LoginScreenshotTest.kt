package com.khangtm.pokepoke.feature.auth.impl.presentation.login

import androidx.compose.material3.SnackbarHostState
import com.khangtm.pokepoke.core.testing.ScreenshotDevices
import com.khangtm.pokepoke.core.testing.runComposeScreenshotLightDark
import com.khangtm.pokepoke.ui.designsystem.PokeTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = ScreenshotDevices.PHONE)
class LoginScreenshotTest {

    private fun capture(name: String, state: LoginUiState) = runComposeScreenshotLightDark(name) { dark ->
        PokeTheme(dark) { LoginScreen(state, onAction = {}, snackbarHostState = SnackbarHostState()) }
    }

    @Test
    fun empty() = capture("login_empty", LoginSamples.empty)

    @Test
    fun filled() = capture("login_filled", LoginSamples.filled)

    @Test
    fun invalidCredentials() = capture("login_invalid_credentials", LoginSamples.invalidCredentials)

    @Test
    fun submitting() = capture("login_submitting", LoginSamples.submitting)
}
