package com.khangtm.pokepoke.feature.favourite.impl.domain

import com.khangtm.pokepoke.business.domain.favourite.RefreshFavouritesUseCase
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.feature.auth.api.SessionInitializer
import javax.inject.Inject

/** Loads the user's favourites from the server right after login (the counterpart of [FavouriteSessionCleaner]). */
internal class FavouriteSessionInitializer @Inject constructor(
    private val refreshFavourites: RefreshFavouritesUseCase,
) : SessionInitializer {
    override suspend fun onLoggedIn(): AppResult<Unit> = refreshFavourites()
}
