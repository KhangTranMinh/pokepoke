package com.khangtm.pokepoke.feature.details.impl.presentation.details

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.test.core.app.ApplicationProvider
import com.khangtm.pokepoke.business.domain.pokemon.PokemonType
import com.khangtm.pokepoke.business.domain.pokemon.StatType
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
class DetailsScreenTest {

    private fun string(id: Int, vararg args: Any): String =
        ApplicationProvider.getApplicationContext<android.content.Context>().getString(id, *args)

    private fun ComposeUiTest.show(
        state: DetailsUiState,
        actions: MutableList<DetailsUiAction> = mutableListOf(),
    ) = setContent {
        PokeTheme { DetailsScreen(state, onAction = { actions += it }, snackbarHostState = SnackbarHostState()) }
    }

    /** The list is lazy: scroll until [text] is composed, then return its node. */
    private fun ComposeUiTest.scrollToText(text: String): SemanticsNodeInteraction {
        onNode(hasScrollAction()).performScrollToNode(hasText(text))
        return onNodeWithText(text)
    }

    @Test
    fun `loading shows the spinner and no favourite button`() = runComposeUiTest {
        show(DetailsSamples.loading)

        onNodeWithContentDescription(string(R.string.ui_loading)).assertIsDisplayed()
        onNodeWithContentDescription(string(R.string.details_add_favourite)).assertDoesNotExist()
    }

    @Test
    fun `the back button sends Back`() = runComposeUiTest {
        val actions = mutableListOf<DetailsUiAction>()
        show(DetailsSamples.loading, actions)

        onNodeWithContentDescription(string(R.string.designsystem_back)).performClick()

        assertEquals(listOf<DetailsUiAction>(DetailsUiAction.Back), actions)
    }

    @Test
    fun `error shows the message and retry sends Retry`() = runComposeUiTest {
        val actions = mutableListOf<DetailsUiAction>()
        show(DetailsSamples.error, actions)

        onNodeWithText(string(R.string.ui_error_no_connection_title)).assertIsDisplayed()
        onNodeWithText(string(R.string.ui_retry)).performClick()

        assertEquals(listOf<DetailsUiAction>(DetailsUiAction.Retry), actions)
    }

    @Test
    fun `content shows the header, about, abilities and stats`() = runComposeUiTest {
        show(DetailsSamples.content)

        onAllNodesWithText("Ivysaur").onFirst().assertIsDisplayed()
        onNodeWithText("#0002").assertIsDisplayed()
        onNodeWithText(string(R.string.details_type_grass)).assertIsDisplayed()
        onNodeWithText(string(R.string.details_type_poison)).assertIsDisplayed()
        onNodeWithText("1.0 m").assertIsDisplayed()
        onNodeWithText("13.0 kg").assertIsDisplayed()
        onNodeWithText("142").assertIsDisplayed()
        scrollToText("Overgrow").assertIsDisplayed()
        onNodeWithText("Chlorophyll").assertIsDisplayed()
        onNodeWithText(string(R.string.details_hidden_ability)).assertIsDisplayed()
        scrollToText(string(R.string.details_stat_special_attack)).assertIsDisplayed()
    }

    @Test
    fun `a missing base experience shows a dash`() = runComposeUiTest {
        show(DetailsSamples.offline)

        onNodeWithText("—").assertIsDisplayed()
    }

    @Test
    fun `offline content shows the banner`() = runComposeUiTest {
        show(DetailsSamples.offline)

        onNodeWithText(string(R.string.ui_offline_banner)).assertIsDisplayed()
    }

    @Test
    fun `the evolution chain shows the conditions and a click sends OpenEvolution`() = runComposeUiTest {
        val actions = mutableListOf<DetailsUiAction>()
        show(DetailsSamples.content, actions)

        scrollToText(string(R.string.details_evo_level, 16)).assertIsDisplayed()
        scrollToText(string(R.string.details_evo_level, 32)).assertIsDisplayed()
        scrollToText("Venusaur").performClick()

        assertEquals(listOf<DetailsUiAction>(DetailsUiAction.OpenEvolution(3)), actions)
    }

    @Test
    fun `an item evolution shows the item name`() = runComposeUiTest {
        show(DetailsSamples.offline)

        scrollToText(string(R.string.details_evo_item, "Water Stone"))
            .assertIsDisplayed()
    }

    @Test
    fun `a Pokemon that does not evolve says so`() = runComposeUiTest {
        show(DetailsSamples.noEvolution)

        scrollToText(string(R.string.details_no_evolution)).assertIsDisplayed()
    }

    @Test
    fun `the favourite button reflects the state and sends ToggleFavourite`() = runComposeUiTest {
        val actions = mutableListOf<DetailsUiAction>()
        show(DetailsSamples.content, actions)
        onNodeWithContentDescription(string(R.string.details_add_favourite)).performClick()
        assertEquals(listOf<DetailsUiAction>(DetailsUiAction.ToggleFavourite), actions)
    }

    @Test
    fun `a favourite shows the remove description`() = runComposeUiTest {
        show(DetailsSamples.favourite)

        onNodeWithContentDescription(string(R.string.details_remove_favourite)).assertIsDisplayed()
    }

    @Test
    fun `a message is shown as a snackbar and reported as shown`() = runComposeUiTest {
        val actions = mutableListOf<DetailsUiAction>()
        show(DetailsSamples.content.copy(message = UiMessage(R.string.details_added_favourite)), actions)

        onNodeWithText(string(R.string.details_added_favourite)).assertIsDisplayed()
        mainClock.advanceTimeBy(10_000)
        waitForIdle()

        assertTrue(DetailsUiAction.MessageShown in actions)
    }

    @Test
    fun `a message is shown as a snackbar over the error screen`() = runComposeUiTest {
        show(DetailsSamples.error.copy(message = UiMessage(R.string.error_favourite_limit_reached_message)))

        onNodeWithText(string(R.string.error_favourite_limit_reached_message)).assertIsDisplayed()
    }

    @Test
    fun `every type and stat has a label and a color`() {
        PokemonType.entries.forEach { assertTrue(it.labelRes() != 0) }
        StatType.entries.forEach { assertTrue(it.labelRes() != 0) }
        assertEquals(Color(0xFFF7D02C), PokemonType.ELECTRIC.color())
        assertEquals(Color.Black, PokemonType.ELECTRIC.color().contentColor())
        assertEquals(Color.White, PokemonType.DRAGON.color().contentColor())
    }

    @Test
    fun `previews provide every sample state`() {
        assertEquals(6, DetailsStateProvider().values.toList().size)
    }
}
