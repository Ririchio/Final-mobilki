package ru.fefu.pokedex.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import ru.fefu.pokedex.data.repository.PokemonRepository
import ru.fefu.pokedex.data.repository.SettingsRepository

@HiltWorker
class PokemonSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val pokemonRepository: PokemonRepository,
    private val settingsRepository: SettingsRepository
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return runCatching {
            val settings = settingsRepository.observeSettings().first()
            pokemonRepository.refreshPokemonCache(limit = settings.listLimit)
        }.fold(
            onSuccess = { Result.success() },
            onFailure = { Result.retry() }
        )
    }
}