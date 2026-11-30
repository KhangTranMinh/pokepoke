package com.khangtm.pokepoke.feature.favourite.impl.domain

import com.khangtm.pokepoke.business.domain.favourite.ClearFavouritesUseCase
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.feature.auth.api.SessionCleaner
import javax.inject.Inject

/** Removes the favourites when the user signs out. */
internal class FavouriteSessionCleaner @Inject constructor(
    private val clearFavourites: ClearFavouritesUseCase,
) : SessionCleaner {
    override suspend fun clear(): AppResult<Unit> = clearFavourites()
}
