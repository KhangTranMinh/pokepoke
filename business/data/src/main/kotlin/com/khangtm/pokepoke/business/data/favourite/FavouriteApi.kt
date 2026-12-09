package com.khangtm.pokepoke.business.data.favourite

import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

/** Pokepoke backend favourite endpoints (backend `docs/api.md` §6) used by [FavouriteRepositoryImpl]; they need the Bearer token. */
internal interface FavouriteApi {
    @GET("v1/me/favourites")
    suspend fun list(): FavouriteListDto

    /** `204`, also when the Pokémon is already a favourite. */
    @PUT("v1/me/favourites/{pokemonId}")
    suspend fun add(@Path("pokemonId") pokemonId: Int)

    /** `204`, also when the Pokémon is not a favourite. */
    @DELETE("v1/me/favourites/{pokemonId}")
    suspend fun remove(@Path("pokemonId") pokemonId: Int)
}
