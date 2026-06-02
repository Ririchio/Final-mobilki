package ru.fefu.pokedex.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        FavoritePokemonEntity::class,
        CachedPokemonEntity::class,
        RecentPokemonEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class PokedexDatabase : RoomDatabase() {
    abstract fun favoritePokemonDao(): FavoritePokemonDao
    abstract fun cachedPokemonDao(): CachedPokemonDao
    abstract fun recentPokemonDao(): RecentPokemonDao
}