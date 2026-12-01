package com.khangtm.pokepoke.debugtool.database

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.khangtm.pokepoke.core.testing.MainDispatcherRule
import com.khangtm.pokepoke.debugtool.DebugLoad
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class DatabaseViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun createDatabase() {
        context.openOrCreateDatabase("pokemon.db", Context.MODE_PRIVATE, null).use { db ->
            db.execSQL("CREATE TABLE pokemon (id INTEGER PRIMARY KEY, name TEXT)")
            (1..150).forEach { db.execSQL("INSERT INTO pokemon VALUES ($it, 'poke$it')") }
        }
    }

    @After
    fun deleteDatabase() {
        context.deleteDatabase("pokemon.db")
    }

    private fun viewModel() = DatabaseViewModel(DatabaseInspector(context, mainDispatcher.testDispatcher))

    private fun DatabaseViewModel.rows() = (uiState.value.rows as DebugLoad.Loaded).value

    @Test
    fun `loads the databases and the tables of one`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()

        vm.onAction(DatabaseUiAction.LoadDatabases)
        advanceUntilIdle()
        assertEquals(DebugLoad.Loaded(listOf("pokemon.db")), vm.uiState.value.databases)

        vm.onAction(DatabaseUiAction.OpenDatabase("pokemon.db"))
        advanceUntilIdle()
        assertEquals(DebugLoad.Loaded(listOf(TableInfo("pokemon", 150))), vm.uiState.value.tables)
    }

    @Test
    fun `an unknown database is a failure`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()

        vm.onAction(DatabaseUiAction.OpenDatabase("nope.db"))
        advanceUntilIdle()

        assertTrue(vm.uiState.value.tables is DebugLoad.Failed)
    }

    @Test
    fun `pages forward and back and stops at the ends`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()
        vm.onAction(DatabaseUiAction.OpenTable("pokemon.db", "pokemon"))
        advanceUntilIdle()
        assertEquals(100, vm.rows().rows.size)

        vm.onAction(DatabaseUiAction.PreviousPage)
        advanceUntilIdle()
        assertEquals(0, vm.uiState.value.page)

        vm.onAction(DatabaseUiAction.NextPage)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.page)
        assertEquals(50, vm.rows().rows.size)

        vm.onAction(DatabaseUiAction.NextPage)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.page)

        vm.onAction(DatabaseUiAction.PreviousPage)
        advanceUntilIdle()
        assertEquals(0, vm.uiState.value.page)
    }

    @Test
    fun `search starts again from the first page`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()
        vm.onAction(DatabaseUiAction.OpenTable("pokemon.db", "pokemon"))
        vm.onAction(DatabaseUiAction.NextPage)
        advanceUntilIdle()

        vm.onAction(DatabaseUiAction.SearchChanged("poke149"))
        vm.onAction(DatabaseUiAction.SubmitSearch)
        advanceUntilIdle()

        assertEquals(0, vm.uiState.value.page)
        assertEquals(listOf("149"), vm.rows().rows.map { it[0] })
    }

    @Test
    fun `a custom statement shows its result and disables paging`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()
        vm.onAction(DatabaseUiAction.OpenTable("pokemon.db", "pokemon"))
        advanceUntilIdle()

        vm.onAction(DatabaseUiAction.SqlChanged("SELECT COUNT(*) AS n FROM pokemon"))
        vm.onAction(DatabaseUiAction.RunSql)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isCustomQuery)
        assertEquals(listOf(listOf("150")), vm.rows().rows)
        vm.onAction(DatabaseUiAction.NextPage)
        assertEquals(0, vm.uiState.value.page)
    }

    @Test
    fun `a statement that is not select or pragma fails and keeps the data`() = runTest(mainDispatcher.testDispatcher) {
        val vm = viewModel()
        vm.onAction(DatabaseUiAction.OpenTable("pokemon.db", "pokemon"))
        advanceUntilIdle()

        vm.onAction(DatabaseUiAction.SqlChanged("DELETE FROM pokemon"))
        vm.onAction(DatabaseUiAction.RunSql)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.rows is DebugLoad.Failed)
        vm.onAction(DatabaseUiAction.SubmitSearch)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isCustomQuery)
        assertEquals(100, vm.rows().rows.size)
    }
}
