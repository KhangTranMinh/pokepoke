package com.khangtm.pokepoke.business.data.pokemon.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** The one place that builds the file database: a cache, so a schema change just rebuilds it. */
internal fun buildPokemonDatabase(context: Context, name: String = PokemonDatabase.NAME): PokemonDatabase =
    Room.databaseBuilder(context, PokemonDatabase::class.java, name)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()

@Database(
    entities = [PokemonEntity::class, PokemonDetailEntity::class, ListMetaEntity::class],
    version = PokemonDatabase.VERSION,
)
internal abstract class PokemonDatabase : RoomDatabase() {
    abstract fun pokemonDao(): PokemonDao

    companion object {
        const val NAME = "pokemon.db"
        const val VERSION = 2
    }
}
