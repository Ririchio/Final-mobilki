package ru.fefu.pokedex.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class RecentPokemonDao {

    @Query("SELECT * FROM recent_pokemon ORDER BY viewedAt DESC")
    abstract fun observeAll(): Flow<List<RecentPokemonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insert(entity: RecentPokemonEntity)

    @Query("DELETE FROM recent_pokemon")
    abstract suspend fun clearAll()

    @Query(
        """
        DELETE FROM recent_pokemon
        WHERE pokemonId NOT IN (
            SELECT pokemonId
            FROM recent_pokemon
            ORDER BY viewedAt DESC
            LIMIT :limit
        )
        """
    )
    abstract suspend fun trimToLimit(limit: Int)

    @Transaction
    open suspend fun insertAndTrim(
        entity: RecentPokemonEntity,
        limit: Int = 50
    ) {
        insert(entity)
        trimToLimit(limit)
    }
}