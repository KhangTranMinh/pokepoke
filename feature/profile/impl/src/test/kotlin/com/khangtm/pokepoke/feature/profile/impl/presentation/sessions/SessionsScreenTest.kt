package com.khangtm.pokepoke.feature.profile.impl.presentation.sessions

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.test.core.app.ApplicationProvider
import com.khangtm.pokepoke.core.testing.ScreenshotDevices
import com.khangtm.pokepoke.ui.designsystem.PokeTheme
import com.khangtm.pokepoke.ui.translation.R
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = ScreenshotDevices.PHONE)
class SessionsScreenTest {

    private fun string(id: Int, vararg args: Any): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(id, *args)

    private fun ComposeUiTest.show(
        state: SessionsUiState,
        actions: MutableList<SessionsUiAction> = mutableListOf(),
    ) = setContent {
        PokeTheme { SessionsScreen(state, onAction = { actions += it }, snackbarHostState = SnackbarHostState()) }
    }

    @Test
    fun `this device is marked and has no sign out button, the other one has`() = runComposeUiTest {
        val actions = mutableListOf<SessionsUiAction>()
        show(SessionsSamples.items, actions)

        onNodeWithText("Google Pixel 9").assertIsDisplayed()
        onNodeWithText(string(R.string.profile_sessions_this_device)).assertIsDisplayed()
        onNodeWithText("Samsung SM-S918B").assertIsDisplayed()
        // Only the other device offers "Sign out".
        onNodeWithText(string(R.string.profile_logout)).performClick()

        assertEquals(listOf<SessionsUiAction>(SessionsUiAction.Revoke(SessionsSamples.otherDevice)), actions)
    }

    @Test
    fun `last active uses the signed-in format`() = runComposeUiTest {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        Locale.setDefault(Locale.US)
        val expected = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.US)
            .format(Date(SessionsSamples.otherDevice.lastUsedAtEpochMillis))
        show(SessionsSamples.items)

        onNodeWithText(string(R.string.profile_sessions_last_active, expected)).assertIsDisplayed()
    }

    @Test
    fun `the confirm dialog names the device and confirms or cancels`() = runComposeUiTest {
        val actions = mutableListOf<SessionsUiAction>()
        show(SessionsSamples.confirmRevoke, actions)

        onNodeWithText(string(R.string.profile_sessions_revoke_title, "Samsung SM-S918B")).assertIsDisplayed()
        onNodeWithText(string(R.string.designsystem_cancel)).performClick()
        onNode(hasText(string(R.string.profile_logout)) and hasAnyAncestor(isDialog())).performClick()

        assertEquals(listOf(SessionsUiAction.DismissRevoke, SessionsUiAction.ConfirmRevoke), actions)
    }

    @Test
    fun `the back arrow sends Back`() = runComposeUiTest {
        val actions = mutableListOf<SessionsUiAction>()
        show(SessionsSamples.items, actions)

        onNodeWithContentDescription(string(R.string.designsystem_back)).performClick()

        assertEquals(listOf<SessionsUiAction>(SessionsUiAction.Back), actions)
    }

    @Test
    fun `error shows Retry and sends Retry`() = runComposeUiTest {
        val actions = mutableListOf<SessionsUiAction>()
        show(SessionsSamples.error, actions)

        onNodeWithText(string(R.string.ui_retry)).performClick()

        assertEquals(listOf<SessionsUiAction>(SessionsUiAction.Retry), actions)
    }

    @Test
    fun `empty shows the empty text`() = runComposeUiTest {
        show(SessionsSamples.empty)

        onNodeWithText(string(R.string.profile_sessions_empty)).assertIsDisplayed()
    }
}
