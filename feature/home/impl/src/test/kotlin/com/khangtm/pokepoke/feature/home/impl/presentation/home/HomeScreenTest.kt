package com.khangtm.pokepoke.feature.home.impl.presentation.home

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.test.core.app.ApplicationProvider
import com.khangtm.pokepoke.core.testing.ScreenshotDevices
import com.khangtm.pokepoke.ui.common.UiMessage
import com.khangtm.pokepoke.ui.designsystem.PokeTheme
import com.khangtm.pokepoke.ui.translation.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = ScreenshotDevices.PHONE)
class HomeScreenTest {

    private fun string(id: Int, vararg args: Any): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(id, *args)

    private fun ComposeUiTest.show(
        state: HomeUiState,
        actions: MutableList<HomeUiAction> = mutableListOf(),
    ) = setContent {
        PokeTheme { HomeScreen(state, onAction = { actions += it }, snackbarHostState = SnackbarHostState()) }
    }

    @Test
    fun `loading shows the spinner and the search field`() = runComposeUiTest {
        show(HomeSamples.loading)

        onNodeWithContentDescription(string(R.string.ui_loading)).assertIsDisplayed()
        onNodeWithText(string(R.string.home_search_hint)).assertIsDisplayed()
    }

    @Test
    fun `content shows the cards and a click opens the details`() = runComposeUiTest {
        val actions = mutableListOf<HomeUiAction>()
        show(HomeSamples.content, actions)

        onNodeWithText("Bulbasaur").assertIsDisplayed()
        onNodeWithText("#0001").assertIsDisplayed()
        onNodeWithText("Bulbasaur").performClick()

        assertTrue(HomeUiAction.OpenDetails(1) in actions)
    }

    @Test
    fun `near the end of the list asks for more`() = runComposeUiTest {
        val actions = mutableListOf<HomeUiAction>()
        show(HomeSamples.content, actions)
        waitForIdle()

        assertTrue(HomeUiAction.ReachEnd in actions)
    }

    @Test
    fun `offline shows the banner`() = runComposeUiTest {
        show(HomeSamples.offline)

        onNodeWithText(string(R.string.ui_offline_banner)).assertIsDisplayed()
    }

    @Test
    fun `initial error shows the error and retry sends Retry`() = runComposeUiTest {
        val actions = mutableListOf<HomeUiAction>()
        show(HomeSamples.initialError, actions)

        onNodeWithText(string(R.string.ui_error_no_connection_title)).assertIsDisplayed()
        onNodeWithText(string(R.string.ui_retry)).performClick()

        assertEquals(listOf<HomeUiAction>(HomeUiAction.Retry), actions)
    }

    @Test
    fun `load more error footer retries`() = runComposeUiTest {
        val actions = mutableListOf<HomeUiAction>()
        show(HomeSamples.loadMoreError.copy(items = HomeSamples.items.take(2)), actions)

        onNodeWithText(string(R.string.ui_load_more_error)).assertIsDisplayed()
        onNodeWithText(string(R.string.ui_retry)).performClick()

        assertTrue(HomeUiAction.RetryLoadMore in actions)
    }

    @Test
    fun `typing and submitting the search send their actions`() = runComposeUiTest {
        val actions = mutableListOf<HomeUiAction>()
        show(HomeSamples.content, actions)

        onNodeWithText(string(R.string.home_search_hint)).performTextInput("p")
        onNodeWithText(string(R.string.home_search_hint)).performImeAction()

        assertTrue(HomeUiAction.QueryChanged("p") in actions)
        assertTrue(HomeUiAction.SubmitSearch in actions)
    }

    @Test
    fun `clear button sends ClearSearch`() = runComposeUiTest {
        val actions = mutableListOf<HomeUiAction>()
        show(HomeSamples.searchFound, actions)

        onNodeWithContentDescription(string(R.string.designsystem_clear)).performClick()

        assertEquals(listOf<HomeUiAction>(HomeUiAction.ClearSearch), actions)
    }

    @Test
    fun `search found shows the card that opens the details`() = runComposeUiTest {
        val actions = mutableListOf<HomeUiAction>()
        show(HomeSamples.searchFound, actions)

        onNodeWithText("Bulbasaur").assertDoesNotExist()
        onNodeWithText("Pikachu").performClick()

        assertTrue(HomeUiAction.OpenDetails(25) in actions)
    }

    @Test
    fun `search with several results shows every card and opens the tapped one`() = runComposeUiTest {
        val actions = mutableListOf<HomeUiAction>()
        show(HomeSamples.searchMany, actions)

        onNodeWithText("Pikachu").assertIsDisplayed()
        onNodeWithText("Pikachu Rock Star").assertIsDisplayed()
        onNodeWithText("Raichu").performClick()

        assertTrue(HomeUiAction.OpenDetails(26) in actions)
    }

    @Test
    fun `an offline search result shows the offline banner`() = runComposeUiTest {
        show(HomeSamples.searchOffline)
        onNodeWithText(string(R.string.ui_offline_banner)).assertIsDisplayed()
    }

    @Test
    fun `an online search result has no offline banner`() = runComposeUiTest {
        show(HomeSamples.searchMany)
        onNodeWithText(string(R.string.ui_offline_banner)).assertDoesNotExist()
    }

    @Test
    fun `search loading shows the spinner`() = runComposeUiTest {
        show(HomeSamples.searchLoading)

        onNodeWithContentDescription(string(R.string.ui_loading)).assertIsDisplayed()
    }

    @Test
    fun `search not found shows the query in the message`() = runComposeUiTest {
        show(HomeSamples.searchNotFound)

        onNodeWithText(string(R.string.home_search_not_found, "pikachuu")).assertIsDisplayed()
    }

    @Test
    fun `search error retries the search`() = runComposeUiTest {
        val actions = mutableListOf<HomeUiAction>()
        show(HomeSamples.searchError, actions)

        onNodeWithText(string(R.string.ui_retry)).performClick()

        assertEquals(listOf<HomeUiAction>(HomeUiAction.SubmitSearch), actions)
    }

    @Test
    fun `a message is shown as a snackbar and reported as shown`() = runComposeUiTest {
        val actions = mutableListOf<HomeUiAction>()
        show(HomeSamples.content.copy(message = UiMessage(R.string.ui_error_unknown_message)), actions)

        onNodeWithText(string(R.string.ui_error_unknown_message)).assertIsDisplayed()
        mainClock.advanceTimeBy(10_000)
        waitForIdle()

        assertTrue(HomeUiAction.MessageShown in actions)
    }

    @Test
    fun `detail placeholder shows its text`() = runComposeUiTest {
        setContent { PokeTheme { DetailPlaceholder() } }

        onNodeWithText(string(R.string.home_detail_placeholder)).assertIsDisplayed()
    }

    @Test
    fun `previews provide every sample state`() {
        assertEquals(9, HomeStateProvider().values.toList().size)
    }
}
