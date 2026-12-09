package com.khangtm.pokepoke.feature.home.impl.presentation.home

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
class HomeScreenshotTest {

    private fun capture(name: String, state: HomeUiState) = runComposeScreenshotLightDark(name) { dark ->
        PokeTheme(dark) { HomeScreen(state, onAction = {}, snackbarHostState = SnackbarHostState()) }
    }

    @Test
    fun loading() = capture("home_loading", HomeSamples.loading)

    @Test
    fun content() = capture("home_content", HomeSamples.content)

    @Test
    fun offline() = capture("home_offline", HomeSamples.offline)

    @Test
    fun initialError() = capture("home_initial_error", HomeSamples.initialError)

    @Test
    fun loadingMore() = capture("home_loading_more", HomeSamples.loadingMore)

    @Test
    fun loadMoreError() = capture("home_load_more_error", HomeSamples.loadMoreError)

    @Test
    fun searchLoading() = capture("home_search_loading", HomeSamples.searchLoading)

    @Test
    fun searchFound() = capture("home_search_found", HomeSamples.searchFound)

    @Test
    fun searchMany() = capture("home_search_many", HomeSamples.searchMany)

    @Test
    fun searchOffline() = capture("home_search_offline", HomeSamples.searchOffline)

    @Test
    fun searchNotFound() = capture("home_search_not_found", HomeSamples.searchNotFound)

    @Test
    fun searchError() = capture("home_search_error", HomeSamples.searchError)
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = ScreenshotDevices.TABLET)
class HomeTabletScreenshotTest {

    @Test
    fun contentOnWideScreen() = runComposeScreenshotLightDark("home_content_w841") { dark ->
        PokeTheme(dark) { HomeScreen(HomeSamples.content, onAction = {}, snackbarHostState = SnackbarHostState()) }
    }
}
