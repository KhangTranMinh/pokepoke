package com.khangtm.pokepoke.debugtool.database

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class DatabaseInspectorTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val inspector = DatabaseInspector(context, UnconfinedTestDispatcher())

    @Before
    fun createDatabase() {
        context.openOrCreateDatabase("pokemon.db", Context.MODE_PRIVATE, null).use { db ->
            db.execSQL("CREATE TABLE pokemon (id INTEGER PRIMARY KEY, name TEXT, note TEXT, data BLOB)")
            db.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
            db.execSQL("CREATE TABLE \"odd \"\"name\" (a TEXT)")
            db.execSQL("INSERT INTO \"odd \"\"name\" VALUES ('x')")
            (1..250).forEach { id ->
                db.execSQL("INSERT INTO pokemon (id, name, note) VALUES ($id, 'poke$id', ${if (id == 7) "NULL" else "'100%_done'"})")
            }
            db.execSQL("UPDATE pokemon SET data = x'0102' WHERE id = 1")
        }
        // Side files must not be listed.
        context.getDatabasePath("pokemon.db-journal").writeText("")
    }

    @After
    fun deleteDatabase() {
        context.deleteDatabase("pokemon.db")
    }

    private fun <T> DbOutcome<T>.ok(): T = (this as DbOutcome.Ok).value

    @Test
    fun `lists databases without journal wal and shm files`() = runTest {
        context.getDatabasePath("pokemon.db-wal").writeText("")
        context.getDatabasePath("pokemon.db-shm").writeText("")

        assertEquals(listOf("pokemon.db"), inspector.databases())
    }

    @Test
    fun `lists tables with row counts and hides the internal ones`() = runTest {
        val tables = inspector.tables("pokemon.db").ok()

        assertEquals(listOf("odd \"name", "pokemon"), tables.map { it.name })
        assertEquals(250L, tables.first { it.name == "pokemon" }.rowCount)
        assertEquals(1L, tables.first { it.name == "odd \"name" }.rowCount)
    }

    @Test
    fun `reads columns and the first page of 100 rows`() = runTest {
        val result = inspector.rows("pokemon.db", "pokemon", page = 0, search = "").ok()

        assertEquals(listOf("id", "name", "note", "data"), result.columns)
        assertEquals(100, result.rows.size)
        assertTrue(result.hasMore)
        assertEquals("1", result.rows.first()[0])
        assertEquals("<blob 2 bytes>", result.rows.first()[3])
        assertEquals(null, result.rows[6][2])
    }

    @Test
    fun `the last page has no next page`() = runTest {
        val result = inspector.rows("pokemon.db", "pokemon", page = 2, search = "").ok()

        assertEquals(50, result.rows.size)
        assertFalse(result.hasMore)
        assertEquals("201", result.rows.first()[0])
    }

    @Test
    fun `search matches any column and treats percent and underscore literally`() = runTest {
        assertEquals(listOf("250"), inspector.rows("pokemon.db", "pokemon", 0, "poke250").ok().rows.map { it[0] })
        val literal = inspector.rows("pokemon.db", "pokemon", 0, "0%_d").ok()
        assertEquals(100, literal.rows.size)
        assertTrue(literal.hasMore)
        assertEquals(0, inspector.rows("pokemon.db", "pokemon", 0, "100x_done").ok().rows.size)
        assertEquals(listOf("x"), inspector.rows("pokemon.db", "odd \"name", 0, "").ok().rows.map { it[0] })
    }

    @Test
    fun `runs select and pragma statements`() = runTest {
        val select = inspector.query("pokemon.db", "select name from pokemon where id = 3;").ok()
        assertEquals(listOf("name"), select.columns)
        assertEquals(listOf(listOf("poke3")), select.rows)

        val pragma = inspector.query("pokemon.db", "PRAGMA table_info(pokemon)").ok()
        assertEquals(4, pragma.rows.size)
    }

    @Test
    fun `refuses statements that are not select or pragma and changes nothing`() = runTest {
        val outcome = inspector.query("pokemon.db", "DELETE FROM pokemon")

        assertTrue(outcome is DbOutcome.Failed)
        assertEquals(250L, inspector.tables("pokemon.db").ok().first { it.name == "pokemon" }.rowCount)
    }

    @Test
    fun `reports sql errors and unknown databases as failures`() = runTest {
        assertTrue(inspector.query("pokemon.db", "SELECT * FROM missing") is DbOutcome.Failed)
        assertTrue(inspector.tables("nope.db") is DbOutcome.Failed)
        assertTrue(inspector.rows("pokemon.db", "missing", 0, "") is DbOutcome.Failed)
    }
}
