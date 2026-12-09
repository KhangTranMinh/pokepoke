package com.khangtm.pokepoke.business.data.db

import android.content.Context
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.khangtm.pokepoke.business.data.favourite.db.FAVOURITE_MIGRATIONS
import com.khangtm.pokepoke.business.data.favourite.db.FavouriteDatabase
import com.khangtm.pokepoke.business.data.favourite.db.FavouriteEntity
import com.khangtm.pokepoke.business.data.favourite.db.buildFavouriteDatabase
import com.khangtm.pokepoke.business.data.pokemon.db.PokemonDatabase
import com.khangtm.pokepoke.business.data.pokemon.db.buildPokemonDatabase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Room migration tests (contracts.md 8b.2). Schemas come from `business/data/schemas`, which the `pokepoke.room`
 * convention plugin adds to the test assets.
 */
@RunWith(RobolectricTestRunner::class)
class RoomMigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), FavouriteDatabase::class.java)

    private val pokemonHelper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), PokemonDatabase::class.java)

    private fun schemaExists(databaseClass: Class<*>, version: Int): Boolean =
        runCatching { context.assets.open("${databaseClass.canonicalName}/$version.json").close() }.isSuccess

    @Test
    fun `an exported schema file exists for the current version of both databases`() {
        assertTrue("FavouriteDatabase ${FavouriteDatabase.VERSION}.json is missing", schemaExists(FavouriteDatabase::class.java, FavouriteDatabase.VERSION))
        assertTrue("PokemonDatabase ${PokemonDatabase.VERSION}.json is missing", schemaExists(PokemonDatabase::class.java, PokemonDatabase.VERSION))
    }

    @Test
    fun `favourite rows survive a migration from every version to the current one`() = runTest {
        for (from in 1..FavouriteDatabase.VERSION) {
            val name = "favourite-migration-from-$from"
            helper.createDatabase(name, from).use { seedFavourite(it, from) }
            helper.runMigrationsAndValidate(name, FavouriteDatabase.VERSION, true, *FAVOURITE_MIGRATIONS).close()

            val database = buildFavouriteDatabase(context, name)
            try {
                val dao = database.favouriteDao()
                assertEquals("from version $from", FavouriteEntity(25, 1000), dao.find(25))
                assertEquals("from version $from", FavouriteEntity(133, 2000), dao.find(133))
            } finally {
                database.close()
            }
        }
    }

    @Test
    fun `favourite database is never destructive, even when the file is newer than the app`() {
        val name = "favourite-not-destructive"
        helper.createDatabase(name, FavouriteDatabase.VERSION).use {
            seedFavourite(it, FavouriteDatabase.VERSION)
            it.version = FavouriteDatabase.VERSION + 1
        }

        // With fallbackToDestructiveMigration the rows would be wiped silently; without it Room refuses to open.
        val database = buildFavouriteDatabase(context, name)
        try {
            assertThrows(IllegalStateException::class.java) { database.openHelper.writableDatabase }
        } finally {
            database.close()
        }
        val raw = context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null)
        raw.use {
            it.rawQuery("SELECT COUNT(*) FROM favourite", null).use { c ->
                c.moveToFirst()
                assertEquals(2, c.getInt(0))
            }
        }
    }

    @Test
    fun `pokemon cache from an older version opens without a crash and is dropped`() {
        for (from in 1 until PokemonDatabase.VERSION) {
            val name = "pokemon-from-$from"
            pokemonHelper.createDatabase(name, from).use {
                it.execSQL("INSERT INTO pokemon (id, name, image_url, list_position) VALUES (25, 'pikachu', 'img', 0)")
                it.execSQL("INSERT INTO list_meta (id, total_count) VALUES (0, 1)")
            }

            val database = buildPokemonDatabase(context, name)
            try {
                database.openHelper.writableDatabase.query("SELECT COUNT(*) FROM pokemon").use { c ->
                    c.moveToFirst()
                    assertEquals("from version $from", 0, c.getInt(0))
                }
                database.openHelper.writableDatabase.query("SELECT COUNT(*) FROM list_meta").use { c ->
                    c.moveToFirst()
                    assertEquals(0, c.getInt(0))
                }
            } finally {
                database.close()
            }
        }
    }

    /** Seeds the old [version]; a new version needs its own branch here because the SQL changes with the schema. */
    private fun seedFavourite(db: SupportSQLiteDatabase, version: Int) {
        when (version) {
            1 -> {
                db.execSQL("INSERT INTO favourite (pokemon_id, added_at) VALUES (25, 1000)")
                db.execSQL("INSERT INTO favourite (pokemon_id, added_at) VALUES (133, 2000)")
            }
            else -> error("Add a seed for FavouriteDatabase version $version")
        }
    }
}
