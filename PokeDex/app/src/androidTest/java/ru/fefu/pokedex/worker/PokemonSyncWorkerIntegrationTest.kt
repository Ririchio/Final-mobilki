package ru.fefu.pokedex.worker

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ru.fefu.pokedex.data.local.PokedexDatabase
import ru.fefu.pokedex.data.repository.PokemonRepository
import ru.fefu.pokedex.data.repository.SettingsRepository
import ru.fefu.pokedex.fakes.FinalFakePokeApi
import ru.fefu.pokedex.fakes.FinalTestPokemonFactory

@RunWith(AndroidJUnit4::class)
class PokemonSyncWorkerIntegrationTest {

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
            "worker_test_${System.nanoTime()}.preferences_pb"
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
    fun doWork_refreshes_cache_and_returns_success() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        val workerFactory = object : WorkerFactory() {
            override fun createWorker(
                appContext: android.content.Context,
                workerClassName: String,
                workerParameters: WorkerParameters
            ): ListenableWorker? {
                return if (workerClassName == PokemonSyncWorker::class.java.name) {
                    PokemonSyncWorker(
                        appContext = appContext,
                        workerParams = workerParameters,
                        pokemonRepository = repository,
                        settingsRepository = settingsRepository
                    )
                } else {
                    null
                }
            }
        }

        val worker = TestListenableWorkerBuilder<PokemonSyncWorker>(context)
            .setWorkerFactory(workerFactory)
            .build()

        val result = worker.doWork()
        val cached = repository.observeCachedPokemonList().first()

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(3, cached.size)
        assertEquals("bulbasaur", cached[0].name)
    }

    @Test
    fun doWork_returns_retry_when_sync_fails() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        api.shouldFailList = true

        val workerFactory = object : WorkerFactory() {
            override fun createWorker(
                appContext: android.content.Context,
                workerClassName: String,
                workerParameters: WorkerParameters
            ): ListenableWorker? {
                return if (workerClassName == PokemonSyncWorker::class.java.name) {
                    PokemonSyncWorker(
                        appContext = appContext,
                        workerParams = workerParameters,
                        pokemonRepository = repository,
                        settingsRepository = settingsRepository
                    )
                } else {
                    null
                }
            }
        }

        val worker = TestListenableWorkerBuilder<PokemonSyncWorker>(context)
            .setWorkerFactory(workerFactory)
            .build()

        val result = worker.doWork()
        val cached = repository.observeCachedPokemonList().first()

        assertEquals(ListenableWorker.Result.retry(), result)
        assertTrue(cached.isEmpty())
    }
}