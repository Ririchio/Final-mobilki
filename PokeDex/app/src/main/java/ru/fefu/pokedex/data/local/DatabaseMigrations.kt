package ru.fefu.pokedex.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseMigrations {

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS cached_pokemon (
                    pokemonId INTEGER NOT NULL,
                    name TEXT NOT NULL,
                    imageUrl TEXT NOT NULL,
                    position INTEGER NOT NULL,
                    cachedAt INTEGER NOT NULL,
                    PRIMARY KEY(pokemonId)
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS recent_pokemon (
                    pokemonId INTEGER NOT NULL,
                    name TEXT NOT NULL,
                    imageUrl TEXT NOT NULL,
                    viewedAt INTEGER NOT NULL,
                    PRIMARY KEY(pokemonId)
                )
                """.trimIndent()
            )
        }
    }
}