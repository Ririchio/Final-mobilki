package ru.fefu.pokedex.data.repository

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ru.fefu.pokedex.data.local.PokedexDatabase
import ru.fefu.pokedex.fakes.FinalFakePokeApi
import ru.fefu.pokedex.fakes.FinalTestPokemonFactory

@RunWith(AndroidJUnit4::class)
class PokemonRepositoryOfflineCacheIntegrationTest {

    private lateinit var db: PokedexDatabase
    private lateinit var repository: PokemonRepository
    private lateinit var api: FinalFakePokeApi

    @Before
    fun setup() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        db = Room.inMemoryDatabaseBuilder(
            context,
            PokedexDatabase::class.java
        ).allowMainThreadQueries().build()

        api = FinalFakePokeApi().apply {
            listResult = FinalTestPokemonFactory.listResponse()
        }

        repository = PokemonRepository(
            api = api,
            favoriteDao = db.favoritePokemonDao(),
            cachedPokemonDao = db.cachedPokemonDao(),
            recentPokemonDao = db.recentPokemonDao()
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun refreshPokemonCache_saves_network_items_to_room_cache() = runBlocking {
        repository.refreshPokemonCache(limit = 3)

        val cached = repository.observeCachedPokemonList().first()

        assertEquals(3, cached.size)
        assertEquals("bulbasaur", cached[0].name)
        assertEquals("ivysaur", cached[1].name)
        assertEquals("squirtle", cached[2].name)
    }

    @Test
    fun cachedPokemonList_remains_available_without_network_after_initial_sync() = runBlocking {
        repository.refreshPokemonCache(limit = 3)
        api.shouldFailList = true

        val cached = repository.observeCachedPokemonList().first()

        assertTrue(cached.isNotEmpty())
        assertEquals(3, cached.size)
    }
}