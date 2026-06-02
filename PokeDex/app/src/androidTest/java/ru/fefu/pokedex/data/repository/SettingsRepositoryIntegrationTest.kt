package ru.fefu.pokedex.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsRepositoryIntegrationTest {

    private lateinit var repository: SettingsRepository
    private lateinit var dataStoreFile: File

    @Before
    fun setup() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        dataStoreFile = File(
            context.filesDir,
            "settings_test_${System.nanoTime()}.preferences_pb"
        )

        val dataStore = PreferenceDataStoreFactory.create(
            produceFile = { dataStoreFile }
        )

        repository = SettingsRepository(dataStore)
    }

    @After
    fun tearDown() {
        dataStoreFile.delete()
    }

    @Test
    fun setListLimit_persists_updated_value() = runBlocking {
        repository.setListLimit(300)

        val settings = repository.observeSettings().first()

        assertEquals(300, settings.listLimit)
    }
}