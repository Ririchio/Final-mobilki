package ru.fefu.pokedex.data.model

data class RecentPokemonItem(
    val id: Int,
    val name: String,
    val imageUrl: String,
    val viewedAt: Long
)