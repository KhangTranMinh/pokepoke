package com.khangtm.pokepoke.business.data.pokemon

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/** Pokepoke backend endpoints (backend `docs/api.md` §3) used by [PokemonRepositoryImpl]. */
internal interface PokemonApi {
    @GET("v1/pokemon")
    suspend fun list(@Query("offset") offset: Int, @Query("limit") limit: Int): PokemonListDto

    @GET("v1/pokemon/{id}")
    suspend fun detail(@Path("id") id: Int): PokemonDetailDto

    @GET("v1/pokemon/search")
    suspend fun search(@Query("q") query: String, @Query("limit") limit: Int): PokemonSearchDto
}
