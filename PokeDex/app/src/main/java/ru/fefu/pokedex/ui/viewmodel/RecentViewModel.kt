package ru.fefu.pokedex.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.fefu.pokedex.data.model.RecentPokemonItem
import ru.fefu.pokedex.data.repository.PokemonRepository

@HiltViewModel
class RecentViewModel @Inject constructor(
    private val repository: PokemonRepository
) : ViewModel() {

    val uiState: StateFlow<RecentUiState> = combine(
        repository.observeRecentPokemon(),
        repository.observeFavoriteIds()
    ) { recentItems, favoriteIds ->
        RecentUiState(
            items = recentItems,
            favoriteIds = favoriteIds
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecentUiState()
    )

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearRecentPokemon()
        }
    }

    fun toggleFavorite(item: RecentPokemonItem) {
        viewModelScope.launch {
            if (uiState.value.favoriteIds.contains(item.id)) {
                repository.removeFavorite(item.id)
            } else {
                repository.addFavorite(item.id, item.name, item.imageUrl)
            }
        }
    }
}

data class RecentUiState(
    val items: List<RecentPokemonItem> = emptyList(),
    val favoriteIds: Set<Int> = emptySet()
)