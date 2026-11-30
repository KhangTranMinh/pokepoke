package com.khangtm.pokepoke.feature.details.impl.presentation.details

import androidx.compose.material3.SnackbarHostState
import com.khangtm.pokepoke.core.testing.ScreenshotDevices
import com.khangtm.pokepoke.core.testing.runComposeScreenshotLightDark
import com.khangtm.pokepoke.ui.designsystem.PokeTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private fun capture(name: String, state: DetailsUiState) = runComposeScreenshotLightDark(name) { dark ->
    PokeTheme(dark) { DetailsScreen(state, onAction = {}, snackbarHostState = SnackbarHostState()) }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = ScreenshotDevices.PHONE)
class DetailsScreenshotTest {

    @Test
    fun loading() = capture("details_loading", DetailsSamples.loading)

    @Test
    fun error() = capture("details_error", DetailsSamples.error)

    @Test
    fun content() = capture("details_content", DetailsSamples.content)

    @Test
    fun favourite() = capture("details_favourite", DetailsSamples.favourite)

    @Test
    fun offline() = capture("details_offline", DetailsSamples.offline)
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = ScreenshotDevices.TABLET)
class DetailsTabletScreenshotTest {

    @Test
    fun contentOnWideScreen() = capture("details_content_w841", DetailsSamples.content)
}

/** Tall screen so the evolution section (below the fold on a phone) is captured too. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h1600dp-xxhdpi")
class DetailsTallScreenshotTest {

    @Test
    fun chain() = capture("details_content_tall", DetailsSamples.content)

    @Test
    fun branches() = capture("details_offline_tall", DetailsSamples.offline)

    @Test
    fun noEvolution() = capture("details_no_evolution_tall", DetailsSamples.noEvolution)
}
