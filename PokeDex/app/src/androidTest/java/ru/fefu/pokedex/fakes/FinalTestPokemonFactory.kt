package ru.fefu.pokedex.fakes

import ru.fefu.pokedex.data.model.OfficialArtwork
import ru.fefu.pokedex.data.model.OtherSprites
import ru.fefu.pokedex.data.model.PokemonDetail
import ru.fefu.pokedex.data.model.PokemonListItem
import ru.fefu.pokedex.data.model.PokemonListResponse
import ru.fefu.pokedex.data.model.PokemonType
import ru.fefu.pokedex.data.model.Sprites
import ru.fefu.pokedex.data.model.Stat
import ru.fefu.pokedex.data.model.StatInfo
import ru.fefu.pokedex.data.model.TypeInfo

object FinalTestPokemonFactory {

    val bulbasaurItem = PokemonListItem(
        name = "bulbasaur",
        url = "https://pokeapi.co/api/v2/pokemon/1/"
    )

    val ivysaurItem = PokemonListItem(
        name = "ivysaur",
        url = "https://pokeapi.co/api/v2/pokemon/2/"
    )

    val squirtleItem = PokemonListItem(
        name = "squirtle",
        url = "https://pokeapi.co/api/v2/pokemon/7/"
    )

    fun listResponse(): PokemonListResponse {
        return PokemonListResponse(
            count = 3,
            next = null,
            previous = null,
            results = listOf(
                bulbasaurItem,
                ivysaurItem,
                squirtleItem
            )
        )
    }

    fun bulbasaurDetail(): PokemonDetail {
        return pokemonDetail(
            id = 1,
            name = "bulbasaur",
            type = "grass"
        )
    }

    fun ivysaurDetail(): PokemonDetail {
        return pokemonDetail(
            id = 2,
            name = "ivysaur",
            type = "grass"
        )
    }

    fun squirtleDetail(): PokemonDetail {
        return pokemonDetail(
            id = 7,
            name = "squirtle",
            type = "water"
        )
    }

    private fun pokemonDetail(
        id: Int,
        name: String,
        type: String
    ): PokemonDetail {
        return PokemonDetail(
            id = id,
            name = name,
            height = 10,
            weight = 100,
            stats = listOf(
                Stat(
                    baseStat = 50,
                    effort = 0,
                    stat = StatInfo(name = "hp", url = "")
                )
            ),
            types = listOf(
                PokemonType(
                    slot = 1,
                    type = TypeInfo(name = type, url = "")
                )
            ),
            sprites = Sprites(
                frontDefault = null,
                other = OtherSprites(
                    officialArtwork = OfficialArtwork(
                        frontDefault = "https://img/$id.png",
                        frontShiny = null
                    )
                )
            )
        )
    }
}