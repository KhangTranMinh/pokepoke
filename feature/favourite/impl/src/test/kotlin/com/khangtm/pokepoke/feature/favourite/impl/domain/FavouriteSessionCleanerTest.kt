package com.khangtm.pokepoke.feature.favourite.impl.domain

import com.khangtm.pokepoke.business.domain.favourite.FakeFavourites
import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.core.common.AppResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FavouriteSessionCleanerTest {

    private val favourites = FakeFavourites()
    private val cleaner = FavouriteSessionCleaner(favourites.clear)

    @Test
    fun `clear removes every favourite`() = runTest {
        favourites.ids.value = listOf(25, 1)

        assertEquals(AppResult.Success(Unit), cleaner.clear())
        assertEquals(emptyList<Int>(), favourites.ids.value)
    }

    @Test
    fun `a failure of the use case is returned`() = runTest {
        favourites.failWith = AppError.Unknown()

        assertEquals(AppResult.Failure(AppError.Unknown()), cleaner.clear())
    }
}
