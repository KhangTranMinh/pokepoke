package com.khangtm.pokepoke.debugtool.deeplink

import com.khangtm.pokepoke.core.deeplink.DeepLinkConfig
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeeplinkViewModelTest {

    private val config = DeepLinkConfig(schemes = setOf("pokepoke-dev"), hosts = setOf("dev.pokepoke.com"))
    private val notifier = mockk<DebugNotifier>(relaxed = true)

    private fun viewModel() = DeeplinkViewModel(config, notifier)

    @Test
    fun `samples use the scheme and host of the running build`() {
        assertEquals(
            listOf(
                "pokepoke-dev://home",
                "pokepoke-dev://favourite",
                "pokepoke-dev://me",
                "pokepoke-dev://pokemon/25",
                "pokepoke-dev://pokemon/133",
                "https://dev.pokepoke.com/pokemon/6",
                "https://dev.pokepoke.com/me",
                "pokepoke-dev://unknown",
            ),
            viewModel().uiState.value.samples,
        )
    }

    @Test
    fun `picking a sample fills the uri`() {
        val vm = viewModel()

        vm.onAction(DeeplinkUiAction.UriChanged("pokepoke-dev://me"))

        assertEquals("pokepoke-dev://me", vm.uiState.value.uri)
    }

    @Test
    fun `send notification posts the trimmed uri`() {
        every { notifier.send(any()) } returns true
        val vm = viewModel()
        vm.onAction(DeeplinkUiAction.UriChanged(" pokepoke-dev://me "))

        vm.onAction(DeeplinkUiAction.SendNotification)

        verify { notifier.send("pokepoke-dev://me") }
        assertFalse(vm.uiState.value.notificationDenied)
    }

    @Test
    fun `a missing permission is reported and cleared by the next edit`() {
        every { notifier.send(any()) } returns false
        val vm = viewModel()
        vm.onAction(DeeplinkUiAction.UriChanged("pokepoke-dev://me"))

        vm.onAction(DeeplinkUiAction.SendNotification)
        assertTrue(vm.uiState.value.notificationDenied)

        vm.onAction(DeeplinkUiAction.UriChanged("pokepoke-dev://home"))
        assertFalse(vm.uiState.value.notificationDenied)
    }

    @Test
    fun `denied permission result is shown and a blank uri sends nothing`() {
        val vm = viewModel()

        vm.onAction(DeeplinkUiAction.SendNotification)
        verify(exactly = 0) { notifier.send(any()) }
        assertFalse(vm.uiState.value.notificationDenied)

        vm.onAction(DeeplinkUiAction.NotificationPermissionDenied)
        assertTrue(vm.uiState.value.notificationDenied)
    }

    @Test
    fun `canNotify asks the notifier`() {
        every { notifier.canNotify() } returns true

        assertTrue(viewModel().canNotify())
    }
}
