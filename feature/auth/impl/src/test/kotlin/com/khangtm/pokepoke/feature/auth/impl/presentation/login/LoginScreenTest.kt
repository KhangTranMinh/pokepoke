package com.khangtm.pokepoke.feature.auth.impl.presentation.login

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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

    private fun ComposeUiTest.signInButton() =
        onNode(hasText(string(R.string.auth_sign_in)) and hasClickAction())

    @Test
    fun `empty state shows the texts and a disabled Sign in button`() = runComposeUiTest {
        show(LoginSamples.empty)

        onNodeWithText(string(R.string.auth_subtitle)).assertIsDisplayed()
        onNodeWithText(string(R.string.auth_username)).assertIsDisplayed()
        onNodeWithText(string(R.string.auth_password)).assertIsDisplayed()
        onAllNodesWithText(string(R.string.auth_sign_in)).assertCountEquals(2) // title + button
        signInButton().assertIsDisplayed().assertIsNotEnabled()
    }

    @Test
    fun `filled state enables Sign in and click sends Submit`() = runComposeUiTest {
        val actions = mutableListOf<LoginUiAction>()
        show(LoginSamples.filled, actions)

        signInButton().assertIsEnabled().performClick()

        assertEquals(listOf<LoginUiAction>(LoginUiAction.Submit), actions)
    }

    @Test
    fun `typing sends the changed values`() = runComposeUiTest {
        val actions = mutableListOf<LoginUiAction>()
        show(LoginSamples.empty, actions)

        onNodeWithText(string(R.string.auth_username)).performTextInput("a")
        onNodeWithText(string(R.string.auth_password)).performTextInput("b")

        assertEquals(LoginUiAction.UsernameChanged("a"), actions.first())
        assertEquals(LoginUiAction.PasswordChanged("b"), actions.last())
    }

    @Test
    fun `invalid credentials error is shown`() = runComposeUiTest {
        show(LoginSamples.invalidCredentials)

        onNodeWithText(string(R.string.auth_invalid_credentials)).assertIsDisplayed()
    }

    @Test
    fun `no error text before a failed attempt`() = runComposeUiTest {
        show(LoginSamples.filled)

        onNodeWithText(string(R.string.auth_invalid_credentials)).assertDoesNotExist()
    }

    @Test
    fun `password toggle and close send their actions`() = runComposeUiTest {
        val actions = mutableListOf<LoginUiAction>()
        show(LoginSamples.filled, actions)

        onNodeWithContentDescription(string(R.string.designsystem_show_password)).performClick()
        onNodeWithContentDescription(string(R.string.auth_close)).performClick()

        assertEquals(listOf(LoginUiAction.TogglePasswordVisibility, LoginUiAction.Close), actions)
    }

    @Test
    fun `visible password shows the hide toggle`() = runComposeUiTest {
        show(LoginSamples.passwordVisible)

        onNodeWithContentDescription(string(R.string.designsystem_hide_password)).assertIsDisplayed()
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
        show(LoginSamples.filled.copy(message = UiMessage(R.string.ui_error_unknown_message)), actions)

        onNodeWithText(string(R.string.ui_error_unknown_message)).assertIsDisplayed()
        mainClock.advanceTimeBy(10_000)
        waitForIdle()

        assertEquals(listOf<LoginUiAction>(LoginUiAction.MessageShown), actions)
    }

    @Test
    fun `previews provide every sample state`() {
        assertEquals(5, LoginStateProvider().values.toList().size)
    }
}
