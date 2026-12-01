package com.khangtm.pokepoke.debugtool.storage

import com.khangtm.pokepoke.core.securestorage.api.FakeSecureStorageFactory
import com.khangtm.pokepoke.core.storage.api.FakeKeyValueStoreFactory
import com.khangtm.pokepoke.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class StorageViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    @Test
    fun `lists the stores that exist and their entries with type and value`() = runTest(mainDispatcher.testDispatcher) {
        val factory = FakeKeyValueStoreFactory()
        factory.create("app").putString("name", "ash")
        factory.create("app").putBoolean("onboarded", true)
        factory.create("app").putLong("at", 5L)
        factory.create("app").putInt("n", 3)
        val vm = StorageViewModel(factory)

        vm.onAction(StorageUiAction.LoadStores)
        vm.onAction(StorageUiAction.OpenStore("app"))
        advanceUntilIdle()

        assertEquals(listOf("app"), vm.uiState.value.stores)
        assertEquals(
            listOf(
                StorageEntry("at", "Long", "5"),
                StorageEntry("n", "Int", "3"),
                StorageEntry("name", "String", "ash"),
                StorageEntry("onboarded", "Boolean", "true"),
            ),
            vm.uiState.value.entries,
        )
    }

    @Test
    fun `entries follow changes of the store`() = runTest(mainDispatcher.testDispatcher) {
        val factory = FakeKeyValueStoreFactory()
        val store = factory.create("app")
        store.putString("a", "1")
        val vm = StorageViewModel(factory)
        vm.onAction(StorageUiAction.OpenStore("app"))
        advanceUntilIdle()

        store.remove("a")
        advanceUntilIdle()

        assertTrue(vm.uiState.value.entries.isEmpty())
    }
}

class SecureStorageViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val factory = FakeSecureStorageFactory()

    @Test
    fun `shows keys only and masks every value until asked`() = runTest(mainDispatcher.testDispatcher) {
        factory.create("auth").put("token", "abc")
        factory.create("auth").put("refresh", "def")
        val vm = SecureStorageViewModel(factory)

        vm.onAction(SecureStorageUiAction.LoadStores)
        vm.onAction(SecureStorageUiAction.OpenStore("auth"))
        advanceUntilIdle()

        assertEquals(listOf("auth"), vm.uiState.value.stores)
        assertEquals(listOf("refresh", "token"), vm.uiState.value.keys)
        assertTrue(vm.uiState.value.revealed.isEmpty())
    }

    @Test
    fun `tapping a key reveals its value and tapping again masks it`() = runTest(mainDispatcher.testDispatcher) {
        factory.create("auth").put("token", "abc")
        val vm = SecureStorageViewModel(factory)
        vm.onAction(SecureStorageUiAction.OpenStore("auth"))
        advanceUntilIdle()

        vm.onAction(SecureStorageUiAction.ToggleValue("token"))
        advanceUntilIdle()
        assertEquals(mapOf("token" to "abc"), vm.uiState.value.revealed)

        vm.onAction(SecureStorageUiAction.ToggleValue("token"))
        assertTrue(vm.uiState.value.revealed.isEmpty())
    }

    @Test
    fun `a failing read is shown in place of the value`() = runTest(mainDispatcher.testDispatcher) {
        val store = factory.create("auth")
        store.put("token", "abc")
        val vm = SecureStorageViewModel(factory)
        vm.onAction(SecureStorageUiAction.OpenStore("auth"))
        advanceUntilIdle()

        store.failWith = IllegalStateException("cannot decrypt")
        vm.onAction(SecureStorageUiAction.ToggleValue("token"))
        advanceUntilIdle()

        assertEquals("<error: cannot decrypt>", vm.uiState.value.revealed["token"])
    }

    @Test
    fun `toggle before a store is opened does nothing`() = runTest(mainDispatcher.testDispatcher) {
        val vm = SecureStorageViewModel(factory)

        vm.onAction(SecureStorageUiAction.ToggleValue("token"))
        advanceUntilIdle()

        assertTrue(vm.uiState.value.revealed.isEmpty())
    }
}
