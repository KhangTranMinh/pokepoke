package com.khangtm.pokepoke.feature.favourite.impl.presentation.favourite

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
class FavouriteScreenshotTest {

    private fun capture(name: String, state: FavouriteUiState) = runComposeScreenshotLightDark(name) { dark ->
        PokeTheme(dark) { FavouriteScreen(state, onAction = {}, snackbarHostState = SnackbarHostState()) }
    }

    @Test
    fun loading() = capture("favourite_loading", FavouriteSamples.loading)

    @Test
    fun loggedOut() = capture("favourite_logged_out", FavouriteSamples.loggedOut)

    @Test
    fun empty() = capture("favourite_empty", FavouriteSamples.empty)

    @Test
    fun content() = capture("favourite_content", FavouriteSamples.content)

    @Test
    fun error() = capture("favourite_error", FavouriteSamples.error)

    @Test
    fun offline() = capture("favourite_offline", FavouriteSamples.offline)

    @Test
    fun refreshing() = capture("favourite_refreshing", FavouriteSamples.refreshing)
}
