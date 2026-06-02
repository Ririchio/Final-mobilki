package ru.fefu.pokedex.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.fefu.pokedex.data.model.PokemonListItem
import ru.fefu.pokedex.data.repository.PokemonRepository
import ru.fefu.pokedex.data.repository.SettingsRepository

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class PokemonListViewModel @Inject constructor(
    private val repository: PokemonRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val searchInput = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(PokemonListFilter.ALL)
    private val refreshEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private val listLimit: StateFlow<Int> = settingsRepository.observeSettings()
        .map { it.listLimit }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 150
        )

    private val appliedSearchQuery = searchInput
        .map(String::trim)
        .debounce(350)
        .distinctUntilChanged()

    private val syncState: StateFlow<PokemonListSyncState> = combine(
        refreshEvents.onStart { emit(Unit) },
        listLimit
    ) { _, currentListLimit ->
        currentListLimit
    }.flatMapLatest { currentListLimit ->
        flow<PokemonListSyncState> {
            emit(PokemonListSyncState.Loading)
            repository.refreshPokemonCache(limit = currentListLimit)
            emit(PokemonListSyncState.Idle)
        }.catch { throwable ->
            emit(PokemonListSyncState.Error(throwable.message ?: "Network error"))
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PokemonListSyncState.Loading
    )

    private val uiInputs: StateFlow<PokemonListUiInputs> = combine(
        repository.observeFavoriteIds(),
        searchInput,
        appliedSearchQuery,
        selectedFilter,
        listLimit
    ) { favoriteIds, currentInput, appliedQuery, currentFilter, currentListLimit ->
        PokemonListUiInputs(
            favoriteIds = favoriteIds,
            currentInput = currentInput,
            appliedQuery = appliedQuery,
            currentFilter = currentFilter,
            currentListLimit = currentListLimit
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PokemonListUiInputs()
    )

    val uiState: StateFlow<PokemonListUiState> = combine(
        repository.observeCachedPokemonList(),
        syncState,
        uiInputs
    ) { cachedItems, currentSyncState, inputs ->
        val limitedItems = cachedItems.take(inputs.currentListLimit)
        val visibleItems = limitedItems.applySearchAndFilter(
            query = inputs.appliedQuery,
            filter = inputs.currentFilter,
            favoriteIds = inputs.favoriteIds
        )

        val error = when {
            limitedItems.isNotEmpty() -> null
            currentSyncState is PokemonListSyncState.Error -> currentSyncState.message
            else -> null
        }

        PokemonListUiState(
            isLoading = currentSyncState is PokemonListSyncState.Loading && limitedItems.isEmpty(),
            items = visibleItems,
            favoriteIds = inputs.favoriteIds,
            error = error,
            searchQuery = inputs.currentInput,
            selectedFilter = inputs.currentFilter,
            listLimit = inputs.currentListLimit
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PokemonListUiState(isLoading = true)
    )

    fun refresh() {
        refreshEvents.tryEmit(Unit)
    }

    fun onSearchChanged(query: String) {
        searchInput.update { query }
    }

    fun clearSearch() {
        searchInput.update { "" }
    }

    fun setFilter(filter: PokemonListFilter) {
        selectedFilter.update { filter }
    }

    fun toggleFavorite(item: PokemonListItem) {
        viewModelScope.launch {
            if (uiState.value.favoriteIds.contains(item.id)) {
                repository.removeFavorite(item.id)
            } else {
                repository.addFavorite(item.id, item.name, item.imageUrl)
            }
        }
    }
}

data class PokemonListUiState(
    val isLoading: Boolean = false,
    val items: List<PokemonListItem> = emptyList(),
    val favoriteIds: Set<Int> = emptySet(),
    val error: String? = null,
    val searchQuery: String = "",
    val selectedFilter: PokemonListFilter = PokemonListFilter.ALL,
    val listLimit: Int = 150
) {
    val isEmpty: Boolean
        get() = !isLoading && error == null && items.isEmpty()
}

enum class PokemonListFilter {
    ALL,
    FAVORITES
}

private data class PokemonListUiInputs(
    val favoriteIds: Set<Int> = emptySet(),
    val currentInput: String = "",
    val appliedQuery: String = "",
    val currentFilter: PokemonListFilter = PokemonListFilter.ALL,
    val currentListLimit: Int = 150
)

private sealed class PokemonListSyncState {
    object Idle : PokemonListSyncState()
    object Loading : PokemonListSyncState()

    data class Error(
        val message: String
    ) : PokemonListSyncState()
}

private fun List<PokemonListItem>.applySearchAndFilter(
    query: String,
    filter: PokemonListFilter,
    favoriteIds: Set<Int>
): List<PokemonListItem> {
    return asSequence()
        .filter { pokemon ->
            filter != PokemonListFilter.FAVORITES || favoriteIds.contains(pokemon.id)
        }
        .filter { pokemon ->
            query.isEmpty() ||
                    pokemon.name.contains(query, ignoreCase = true) ||
                    pokemon.id.toString().contains(query)
        }
        .toList()
}