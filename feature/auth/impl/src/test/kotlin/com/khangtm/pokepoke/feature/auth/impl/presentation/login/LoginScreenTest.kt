package com.khangtm.pokepoke.feature.auth.impl.presentation.login

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.test.core.app.ApplicationProvider
import com.khangtm.pokepoke.ui.common.UiMessage
import com.khangtm.pokepoke.ui.designsystem.PokeTheme
import com.khangtm.pokepoke.ui.translation.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LoginScreenTest {

    private fun string(id: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(id)

    private fun ComposeUiTest.show(
        state: LoginUiState,
        actions: MutableList<LoginUiAction> = mutableListOf(),
    ) = setContent {
        PokeTheme { LoginScreen(state, onAction = { actions += it }, snackbarHostState = SnackbarHostState()) }
    }

    private fun ComposeUiTest.googleButton() =
        onNode(hasText(string(R.string.auth_continue_with_google)) and hasClickAction())

    @Test
    fun `idle state shows the texts and the Google button`() = runComposeUiTest {
        show(LoginSamples.idle)

        onNodeWithText(string(R.string.auth_title)).assertIsDisplayed()
        onNodeWithText(string(R.string.auth_subtitle)).assertIsDisplayed()
        googleButton().assertIsDisplayed().assertIsEnabled()
    }

    @Test
    fun `click on the Google button sends GoogleClicked`() = runComposeUiTest {
        val actions = mutableListOf<LoginUiAction>()
        show(LoginSamples.idle, actions)

        googleButton().performClick()

        assertEquals(listOf<LoginUiAction>(LoginUiAction.GoogleClicked), actions)
    }

    @Test
    fun `the close button sends Close`() = runComposeUiTest {
        val actions = mutableListOf<LoginUiAction>()
        show(LoginSamples.idle, actions)

        onNodeWithContentDescription(string(R.string.auth_close)).performClick()

        assertEquals(listOf<LoginUiAction>(LoginUiAction.Close), actions)
    }

    @Test
    fun `submitting shows the loading indicator and ignores clicks on the button`() = runComposeUiTest {
        val actions = mutableListOf<LoginUiAction>()
        show(LoginSamples.submitting, actions)

        onNodeWithContentDescription(string(R.string.designsystem_loading), useUnmergedTree = true).assertExists()
        onNodeWithContentDescription(string(R.string.designsystem_loading), useUnmergedTree = true).performClick()

        assertEquals(emptyList<LoginUiAction>(), actions)
    }

    @Test
    fun `a message is shown as a snackbar and reported as shown`() = runComposeUiTest {
        val actions = mutableListOf<LoginUiAction>()
        show(LoginSamples.idle.copy(message = UiMessage(R.string.ui_error_unknown_message)), actions)

        onNodeWithText(string(R.string.ui_error_unknown_message)).assertIsDisplayed()
        mainClock.advanceTimeBy(10_000)
        waitForIdle()

        assertEquals(listOf<LoginUiAction>(LoginUiAction.MessageShown), actions)
    }

    @Test
    fun `previews provide every sample state`() {
        assertEquals(2, LoginStateProvider().values.toList().size)
    }
}
