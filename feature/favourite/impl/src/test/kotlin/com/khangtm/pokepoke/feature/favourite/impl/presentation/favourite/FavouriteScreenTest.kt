package com.khangtm.pokepoke.feature.favourite.impl.presentation.favourite

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
class FavouriteScreenTest {

    private fun string(id: Int, vararg args: Any): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(id, *args)

    private fun ComposeUiTest.show(
        state: FavouriteUiState,
        actions: MutableList<FavouriteUiAction> = mutableListOf(),
    ) = setContent {
        PokeTheme { FavouriteScreen(state, onAction = { actions += it }, snackbarHostState = SnackbarHostState()) }
    }

    @Test
    fun `loading shows the title and the spinner`() = runComposeUiTest {
        show(FavouriteSamples.loading)

        onNodeWithText(string(R.string.favourite_title)).assertIsDisplayed()
        onNodeWithContentDescription(string(R.string.ui_loading)).assertIsDisplayed()
    }

    @Test
    fun `logged out asks to sign in and the button sends Login`() = runComposeUiTest {
        val actions = mutableListOf<FavouriteUiAction>()
        show(FavouriteSamples.loggedOut, actions)

        onNodeWithText(string(R.string.favourite_login_title)).assertIsDisplayed()
        onNodeWithText(string(R.string.favourite_login_action)).performClick()

        assertEquals(listOf<FavouriteUiAction>(FavouriteUiAction.Login), actions)
    }

    @Test
    fun `empty shows the hint`() = runComposeUiTest {
        show(FavouriteSamples.empty)

        onNodeWithText(string(R.string.favourite_empty_title)).assertIsDisplayed()
        onNodeWithText(string(R.string.favourite_empty_message)).assertIsDisplayed()
    }

    @Test
    fun `content shows the cards and a click opens the details`() = runComposeUiTest {
        val actions = mutableListOf<FavouriteUiAction>()
        show(FavouriteSamples.content, actions)

        onNodeWithText("Pikachu").assertIsDisplayed()
        onNodeWithText("#0025").assertIsDisplayed()
        onNodeWithText("Pikachu").performClick()

        assertTrue(FavouriteUiAction.OpenDetails(25) in actions)
    }

    @Test
    fun `the remove button of a card sends Remove`() = runComposeUiTest {
        val actions = mutableListOf<FavouriteUiAction>()
        show(FavouriteUiState(FavouriteContent.Items(FavouriteSamples.items.take(1))), actions)

        onNodeWithContentDescription(string(R.string.favourite_remove)).performClick()

        assertEquals(listOf<FavouriteUiAction>(FavouriteUiAction.Remove(25)), actions)
    }

    @Test
    fun `error shows the message and retry sends Retry`() = runComposeUiTest {
        val actions = mutableListOf<FavouriteUiAction>()
        show(FavouriteSamples.error, actions)

        onNodeWithText(string(R.string.ui_error_no_connection_title)).assertIsDisplayed()
        onNodeWithText(string(R.string.ui_retry)).performClick()

        assertEquals(listOf<FavouriteUiAction>(FavouriteUiAction.Retry), actions)
    }

    @Test
    fun `a message is shown as a snackbar and reported as shown`() = runComposeUiTest {
        val actions = mutableListOf<FavouriteUiAction>()
        show(FavouriteUiState(FavouriteContent.Items(FavouriteSamples.items), message = UiMessage(R.string.favourite_sync_error)), actions)

        onNodeWithText(string(R.string.favourite_sync_error)).assertIsDisplayed()
        mainClock.advanceTimeBy(10_000)
        waitForIdle()

        assertTrue(FavouriteUiAction.MessageShown in actions)
    }

    @Test
    fun `a message is shown as a snackbar when the list is empty`() = runComposeUiTest {
        val actions = mutableListOf<FavouriteUiAction>()
        show(FavouriteUiState(FavouriteContent.Empty, message = UiMessage(R.string.favourite_sync_error)), actions)

        onNodeWithText(string(R.string.favourite_empty_title)).assertIsDisplayed()
        onNodeWithText(string(R.string.favourite_sync_error)).assertIsDisplayed()
        mainClock.advanceTimeBy(10_000)
        waitForIdle()

        assertTrue(FavouriteUiAction.MessageShown in actions)
    }

    @Test
    fun `detail placeholder shows its text`() = runComposeUiTest {
        setContent { PokeTheme { DetailPlaceholder() } }

        onNodeWithText(string(R.string.home_detail_placeholder)).assertIsDisplayed()
    }

    @Test
    fun `previews provide every sample state`() {
        assertEquals(7, FavouriteStateProvider().values.toList().size)
    }

    @Test
    fun `offline cached list shows the offline banner and the items`() = runComposeUiTest {
        show(FavouriteSamples.offline)

        onNodeWithText(string(R.string.ui_offline_banner)).assertIsDisplayed()
        onNodeWithText("Pikachu").assertIsDisplayed()
    }

    @Test
    fun `no banner when the list is not offline`() = runComposeUiTest {
        show(FavouriteSamples.content)

        onNodeWithText(string(R.string.ui_offline_banner)).assertDoesNotExist()
    }

    @Test
    fun `refreshing keeps showing the cached list`() = runComposeUiTest {
        show(FavouriteSamples.refreshing)

        onNodeWithText("Pikachu").assertIsDisplayed()
    }
}
