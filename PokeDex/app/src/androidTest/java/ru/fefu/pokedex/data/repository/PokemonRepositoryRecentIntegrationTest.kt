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
class PokemonRepositoryRecentIntegrationTest {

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
            putDetail("1", FinalTestPokemonFactory.bulbasaurDetail())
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
    fun fetchPokemonDetail_adds_item_to_recent_history() = runBlocking {
        repository.fetchPokemonDetail("1")

        val recent = repository.observeRecentPokemon().first()

        assertEquals(1, recent.size)
        assertEquals(1, recent.first().id)
        assertEquals("bulbasaur", recent.first().name)
    }

    @Test
    fun clearRecentPokemon_removes_recent_items() = runBlocking {
        repository.fetchPokemonDetail("1")
        repository.clearRecentPokemon()

        val recent = repository.observeRecentPokemon().first()

        assertTrue(recent.isEmpty())
    }
}