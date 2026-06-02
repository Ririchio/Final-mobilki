package ru.fefu.pokedex.fakes

import java.util.concurrent.ConcurrentHashMap
import ru.fefu.pokedex.data.api.PokeApi
import ru.fefu.pokedex.data.model.PokemonDetail
import ru.fefu.pokedex.data.model.PokemonListResponse

class FinalFakePokeApi : PokeApi {

    var shouldFailList: Boolean = false
    var shouldFailDetail: Boolean = false

    var listResult: PokemonListResponse = PokemonListResponse(
        count = 0,
        next = null,
        previous = null,
        results = emptyList()
    )

    private val detailMap = ConcurrentHashMap<String, PokemonDetail>()

    fun putDetail(id: String, detail: PokemonDetail) {
        detailMap[id] = detail
    }

    override suspend fun getPokemonList(limit: Int, offset: Int): PokemonListResponse {
        if (shouldFailList) {
            throw IllegalStateException("Network error")
        }

        return listResult.copy(
            results = listResult.results.drop(offset).take(limit)
        )
    }

    override suspend fun getPokemonDetail(id: String): PokemonDetail {
        if (shouldFailDetail) {
            throw IllegalStateException("Detail error")
        }

        return detailMap[id] ?: error("No detail for id=$id")
    }
}