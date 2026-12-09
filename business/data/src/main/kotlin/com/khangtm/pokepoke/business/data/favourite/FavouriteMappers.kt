package com.khangtm.pokepoke.business.data.favourite

import com.khangtm.pokepoke.business.data.favourite.db.FavouriteEntity
import com.khangtm.pokepoke.business.domain.favourite.FavouriteEntry
import java.time.Instant

internal fun FavouriteEntity.toModel(): FavouriteEntry = FavouriteEntry(pokemonId, addedAt)

/** Throws `DateTimeParseException` for an `addedAt` that is not an ISO-8601 instant: call it inside `dataResultOf`. */
internal fun FavouriteItemDto.toEntity(): FavouriteEntity =
    FavouriteEntity(pokemonId = pokemon.id, addedAt = Instant.parse(addedAt).toEpochMilli())
