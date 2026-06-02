package ru.fefu.pokedex.ui.viewmodel

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ru.fefu.pokedex.data.local.PokedexDatabase
import ru.fefu.pokedex.data.repository.PokemonRepository
import ru.fefu.pokedex.data.repository.SettingsRepository
import ru.fefu.pokedex.fakes.FinalFakePokeApi
import ru.fefu.pokedex.fakes.FinalTestPokemonFactory

@RunWith(AndroidJUnit4::class)
class PokemonListViewModelIntegrationTest {

    private lateinit var db: PokedexDatabase
    private lateinit var repository: PokemonRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var api: FinalFakePokeApi
    private lateinit var dataStoreFile: File

    @Before
    fun setup() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        db = Room.inMemoryDatabaseBuilder(
            context,
            PokedexDatabase::class.java
        ).allowMainThreadQueries().build()

        dataStoreFile = File(
            context.filesDir,
            "pokemon_list_vm_test_${System.nanoTime()}.preferences_pb"
        )

        val dataStore = PreferenceDataStoreFactory.create(
            produceFile = { dataStoreFile }
        )

        settingsRepository = SettingsRepository(dataStore)
        settingsRepository.setListLimit(150)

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
        dataStoreFile.delete()
    }

    @Test
    fun cached_items_are_shown_even_when_refresh_fails() = runBlocking {
        repository.refreshPokemonCache(limit = 3)
        api.shouldFailList = true

        val viewModel = PokemonListViewModel(
            repository = repository,
            settingsRepository = settingsRepository
        )

        val state = viewModel.uiState.first { it.items.isNotEmpty() }

        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals(3, state.items.size)
    }

    @Test
    fun favorites_filter_shows_only_favorite_cached_items() = runBlocking {
        repository.refreshPokemonCache(limit = 3)
        repository.addFavorite(
            id = 7,
            name = "squirtle",
            imageUrl = FinalTestPokemonFactory.squirtleItem.imageUrl
        )

        val viewModel = PokemonListViewModel(
            repository = repository,
            settingsRepository = settingsRepository
        )

        viewModel.setFilter(PokemonListFilter.FAVORITES)

        val state = viewModel.uiState.first {
            it.selectedFilter == PokemonListFilter.FAVORITES && it.items.size == 1
        }

        assertEquals(1, state.items.size)
        assertEquals(7, state.items.first().id)
        assertEquals("squirtle", state.items.first().name)
    }
}