package com.khangtm.pokepoke.business.data.favourite.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration

/**
 * Every migration of [FavouriteDatabase]. Shared by [buildFavouriteDatabase] (the app) and the migration test, which
 * walks every version from 1 to [FavouriteDatabase.VERSION]. Raising [FavouriteDatabase.VERSION] needs a new schema
 * file, a migration added here (or an `AutoMigration`) and a seed for the old version in the test (contracts.md 8b.2).
 */
internal val FAVOURITE_MIGRATIONS: Array<Migration> = emptyArray()

/** The one place that builds the file database: user data, so never destructive. */
internal fun buildFavouriteDatabase(context: Context, name: String = FavouriteDatabase.NAME): FavouriteDatabase =
    Room.databaseBuilder(context, FavouriteDatabase::class.java, name)
        .addMigrations(*FAVOURITE_MIGRATIONS)
        .build()

/** User data: `exportSchema = true` and no destructive migration (a schema change needs a real `Migration`). */
@Database(entities = [FavouriteEntity::class], version = FavouriteDatabase.VERSION, exportSchema = true)
internal abstract class FavouriteDatabase : RoomDatabase() {
    abstract fun favouriteDao(): FavouriteDao

    companion object {
        const val NAME = "favourite.db"
        const val VERSION = 1
    }
}
