package com.khangtm.pokepoke.debugtool.network

import com.khangtm.pokepoke.core.testing.MainDispatcherRule
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlinx.coroutines.flow.onEach

class NetworkLogViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val store = NetworkLogStore()

    @Test
    fun `shows the newest call first`() = runTest(mainDispatcher.testDispatcher) {
        val vm = NetworkLogViewModel(store)
        vm.uiState.onEach { }.launchIn(backgroundScope)
        store.add(entry(1))
        store.add(entry(2))
        advanceUntilIdle()

        assertEquals(listOf(2L, 1L), vm.uiState.value.visible.map { it.id })
    }

    @Test
    fun `filter keeps the urls that contain the text ignoring case`() = runTest(mainDispatcher.testDispatcher) {
        val vm = NetworkLogViewModel(store)
        vm.uiState.onEach { }.launchIn(backgroundScope)
        store.add(entry(1, url = "https://example.com/pokemon/1"))
        store.add(entry(2, url = "https://example.com/Login"))

        vm.onAction(NetworkLogUiAction.FilterChanged(" login "))
        advanceUntilIdle()

        assertEquals(listOf(2L), vm.uiState.value.visible.map { it.id })
        assertEquals(2, vm.uiState.value.entries.size)
    }

    @Test
    fun `clear empties the log and entry finds a call by id`() = runTest(mainDispatcher.testDispatcher) {
        val vm = NetworkLogViewModel(store)
        vm.uiState.onEach { }.launchIn(backgroundScope)
        store.add(entry(1))
        advanceUntilIdle()
        assertEquals(1L, vm.uiState.value.entry(1)?.id)

        vm.onAction(NetworkLogUiAction.Clear)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.entries.isEmpty())
        assertNull(vm.uiState.value.entry(1))
    }
}
