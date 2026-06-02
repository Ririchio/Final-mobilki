package ru.fefu.pokedex.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import ru.fefu.pokedex.data.local.CachedPokemonDao
import ru.fefu.pokedex.data.local.DatabaseMigrations
import ru.fefu.pokedex.data.local.FavoritePokemonDao
import ru.fefu.pokedex.data.local.PokedexDatabase
import ru.fefu.pokedex.data.local.RecentPokemonDao

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PokedexDatabase {
        return Room.databaseBuilder(
            context,
            PokedexDatabase::class.java,
            "pokedex.db"
        )
            .addMigrations(DatabaseMigrations.MIGRATION_2_3)
            .build()
    }

    @Provides
    fun provideFavoritePokemonDao(db: PokedexDatabase): FavoritePokemonDao {
        return db.favoritePokemonDao()
    }

    @Provides
    fun provideCachedPokemonDao(db: PokedexDatabase): CachedPokemonDao {
        return db.cachedPokemonDao()
    }

    @Provides
    fun provideRecentPokemonDao(db: PokedexDatabase): RecentPokemonDao {
        return db.recentPokemonDao()
    }
}