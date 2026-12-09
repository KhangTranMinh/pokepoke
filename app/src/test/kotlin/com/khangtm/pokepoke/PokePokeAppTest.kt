package com.khangtm.pokepoke

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.test.core.app.ApplicationProvider
import com.khangtm.pokepoke.ui.designsystem.PokeIcons
import com.khangtm.pokepoke.core.navigation.FakeNavigator
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.core.navigation.TopLevelDestination
import com.khangtm.pokepoke.feature.home.api.HomeNavKey
import com.khangtm.pokepoke.core.navigation.EntryProviderInstaller
import androidx.compose.material3.Text
import com.khangtm.pokepoke.ui.translation.R
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PokePokeAppTest {

    private fun string(id: Int): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(id)

    private val homeInstaller = EntryProviderInstaller { scope ->
        scope.entry<HomeNavKey> { Text(HOME_TEXT) }
    }

    private val homeTab = object : TopLevelDestination {
        override val key: NavKey = HomeNavKey
        override val order = 0
        override val label = R.string.home_tab
        override val icon = PokeIcons.Home
        override val selectedIcon = PokeIcons.HomeSelected
    }

    @Test
    fun `shows the entry registered for the top key`() = runComposeUiTest {
        setContent {
            PokePokeApp(FakeNavigator(listOf(HomeNavKey)), emptySet(), emptySet(), setOf(homeInstaller), onFinish = {})
        }

        onNodeWithText(HOME_TEXT).assertIsDisplayed()
    }

    @Test
    fun `shows nothing and does not crash while the back stack is empty`() = runComposeUiTest {
        setContent {
            PokePokeApp(FakeNavigator(), setOf(homeTab), emptySet(), setOf(homeInstaller), onFinish = {})
        }

        onAllNodesWithText(HOME_TEXT).assertCountEquals(0)
    }

    @Test
    fun `shell shows the registered tabs around the entry and clicking a tab resets to it`() = runComposeUiTest {
        val navigator = FakeNavigator(listOf(HomeNavKey))
        setContent {
            PokePokeApp(navigator, setOf(homeTab), emptySet(), setOf(homeInstaller), onFinish = {})
        }

        onNodeWithText(string(R.string.home_tab)).assertIsSelected()
        onNodeWithText(string(R.string.home_tab)).performClick()

        assertEquals(listOf<NavRequest>(NavRequest.ResetTo(listOf(HomeNavKey))), navigator.requests)
        onNodeWithText(HOME_TEXT).assertIsDisplayed()
    }

    private companion object {
        const val HOME_TEXT = "home entry"
    }
}
