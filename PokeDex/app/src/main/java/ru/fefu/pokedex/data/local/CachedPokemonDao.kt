package ru.fefu.pokedex.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class CachedPokemonDao {

    @Query("SELECT * FROM cached_pokemon ORDER BY position ASC")
    abstract fun observeAll(): Flow<List<CachedPokemonEntity>>

    @Query("SELECT * FROM cached_pokemon ORDER BY position ASC")
    abstract suspend fun getAll(): List<CachedPokemonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(items: List<CachedPokemonEntity>)

    @Query("DELETE FROM cached_pokemon")
    abstract suspend fun clearAll()

    @Transaction
    open suspend fun replaceAll(items: List<CachedPokemonEntity>) {
        clearAll()
        insertAll(items)
    }
}