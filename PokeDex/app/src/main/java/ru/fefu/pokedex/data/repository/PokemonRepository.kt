package ru.fefu.pokedex.data.repository

import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import ru.fefu.pokedex.data.api.PokeApi
import ru.fefu.pokedex.data.local.CachedPokemonDao
import ru.fefu.pokedex.data.local.CachedPokemonEntity
import ru.fefu.pokedex.data.local.FavoritePokemonDao
import ru.fefu.pokedex.data.local.FavoritePokemonEntity
import ru.fefu.pokedex.data.local.RecentPokemonDao
import ru.fefu.pokedex.data.local.RecentPokemonEntity
import ru.fefu.pokedex.data.model.FavoritePokemonItem
import ru.fefu.pokedex.data.model.PokemonDetail
import ru.fefu.pokedex.data.model.PokemonListItem
import ru.fefu.pokedex.data.model.RecentPokemonItem

class PokemonRepository @Inject constructor(
    private val api: PokeApi,
    private val favoriteDao: FavoritePokemonDao,
    private val cachedPokemonDao: CachedPokemonDao,
    private val recentPokemonDao: RecentPokemonDao
) {
    fun observeCachedPokemonList(): Flow<List<PokemonListItem>> {
        return cachedPokemonDao.observeAll()
            .map { items -> items.map(CachedPokemonEntity::toPokemonListItem) }
    }

    suspend fun refreshPokemonCache(limit: Int) {
        val cachedAt = System.currentTimeMillis()
        val networkItems = api.getPokemonList(limit = limit, offset = 0).results

        cachedPokemonDao.replaceAll(
            networkItems.mapIndexed { index, item ->
                item.toCachedPokemonEntity(
                    position = index,
                    cachedAt = cachedAt
                )
            }
        )
    }

    suspend fun fetchPokemonDetail(idOrName: String): PokemonDetail {
        val detail = api.getPokemonDetail(idOrName)

        recentPokemonDao.insertAndTrim(
            entity = detail.toRecentPokemonEntity(
                viewedAt = System.currentTimeMillis()
            )
        )

        return detail
    }

    fun observeRecentPokemon(): Flow<List<RecentPokemonItem>> {
        return recentPokemonDao.observeAll()
            .map { items -> items.map(RecentPokemonEntity::toRecentPokemonItem) }
    }

    suspend fun clearRecentPokemon() {
        recentPokemonDao.clearAll()
    }

    fun observeFavoriteIds(): Flow<Set<Int>> {
        return favoriteDao.observeFavoriteIds()
            .map { it.toSet() }
            .distinctUntilChanged()
    }

    suspend fun addFavorite(id: Int, name: String, imageUrl: String) {
        favoriteDao.insert(
            FavoritePokemonEntity(
                pokemonId = id,
                name = name,
                imageUrl = imageUrl,
                addedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeFavorite(id: Int) {
        favoriteDao.deleteById(id)
    }
}

private fun CachedPokemonEntity.toPokemonListItem(): PokemonListItem {
    return PokemonListItem(
        name = name,
        url = "https://pokeapi.co/api/v2/pokemon/$pokemonId/"
    )
}

private fun RecentPokemonEntity.toRecentPokemonItem(): RecentPokemonItem {
    return RecentPokemonItem(
        id = pokemonId,
        name = name,
        imageUrl = imageUrl,
        viewedAt = viewedAt
    )
}

private fun PokemonListItem.toCachedPokemonEntity(
    position: Int,
    cachedAt: Long
): CachedPokemonEntity {
    return CachedPokemonEntity(
        pokemonId = id,
        name = name,
        imageUrl = imageUrl,
        position = position,
        cachedAt = cachedAt
    )
}

private fun PokemonDetail.toRecentPokemonEntity(
    viewedAt: Long
): RecentPokemonEntity {
    return RecentPokemonEntity(
        pokemonId = id,
        name = name,
        imageUrl = imageUrl,
        viewedAt = viewedAt
    )
}