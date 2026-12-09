package com.khangtm.pokepoke.feature.favourite.impl.domain

import com.khangtm.pokepoke.business.domain.favourite.FakeFavourites
import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.core.common.AppResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FavouriteSessionInitializerTest {

    private val favourites = FakeFavourites()
    private val initializer = FavouriteSessionInitializer(favourites.refresh)

    @Test
    fun `onLoggedIn refreshes the favourites from the server`() = runTest {
        assertEquals(AppResult.Success(Unit), initializer.onLoggedIn())
        assertEquals(1, favourites.refreshCount)
    }

    @Test
    fun `a failure of the use case is returned`() = runTest {
        favourites.failWith = AppError.NoConnection

        assertEquals(AppResult.Failure(AppError.NoConnection), initializer.onLoggedIn())
    }
}
