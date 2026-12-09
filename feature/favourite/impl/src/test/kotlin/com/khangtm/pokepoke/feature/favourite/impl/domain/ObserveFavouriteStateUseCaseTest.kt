package com.khangtm.pokepoke.feature.favourite.impl.domain

import com.khangtm.pokepoke.business.domain.favourite.FakeFavourites
import com.khangtm.pokepoke.business.domain.favourite.FavouritePokemon
import com.khangtm.pokepoke.business.domain.pokemon.PokemonFixtures
import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.feature.auth.api.AuthState
import com.khangtm.pokepoke.feature.auth.api.FakeAuthSession
import com.khangtm.pokepoke.feature.auth.api.Session
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ObserveFavouriteStateUseCaseTest {

    private val auth = FakeAuthSession()
    private val favourites = FakeFavourites().apply {
        summaries[25] = PokemonFixtures.pikachu
        summaries[1] = PokemonFixtures.bulbasaur
    }
    private val useCase = ObserveFavouriteStateUseCaseImpl(auth.observeAuthState, favourites.observeFavouritePokemon)
    private val loggedIn = AppResult.Success(AuthState.LoggedIn(Session("u1", "ash@example.com", "Ash", 1L)))

    @Test
    fun `signed out emits LoggedOut even when favourites exist`() = runTest {
        favourites.ids.value = listOf(25)

        assertEquals(AppResult.Success(FavouriteState.LoggedOut), useCase().first())
    }

    @Test
    fun `signed in emits the favourites newest first`() = runTest {
        auth.state.value = loggedIn
        favourites.ids.value = listOf(25, 1)

        val state = (useCase().first() as AppResult.Success).value

        assertEquals(
            FavouriteState.Items(
                listOf(FavouritePokemon(PokemonFixtures.pikachu, 2L), FavouritePokemon(PokemonFixtures.bulbasaur, 1L)),
            ),
            state,
        )
    }

    @Test
    fun `signed in without favourites emits empty items`() = runTest {
        auth.state.value = loggedIn

        assertEquals(AppResult.Success(FavouriteState.Items(emptyList())), useCase().first())
    }

    @Test
    fun `login and logout switch the state`() = runTest {
        favourites.ids.value = listOf(25)
        val emitted = mutableListOf<AppResult<FavouriteState>>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { useCase().toList(emitted) }

        auth.state.value = loggedIn
        auth.state.value = AppResult.Success(AuthState.LoggedOut)
        job.cancel()

        assertEquals(
            listOf(
                AppResult.Success(FavouriteState.LoggedOut),
                AppResult.Success(FavouriteState.Items(listOf(FavouritePokemon(PokemonFixtures.pikachu, 1L)))),
                AppResult.Success(FavouriteState.LoggedOut),
            ),
            emitted,
        )
    }

    @Test
    fun `adding a favourite while signed in emits again`() = runTest {
        auth.state.value = loggedIn
        val emitted = mutableListOf<AppResult<FavouriteState>>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { useCase().toList(emitted) }

        favourites.ids.value = listOf(25)
        job.cancel()

        assertEquals(2, emitted.size)
        assertEquals(AppResult.Success(FavouriteState.Items(emptyList())), emitted.first())
    }

    @Test
    fun `an auth failure is propagated`() = runTest {
        auth.state.value = AppResult.Failure(AppError.Unknown())

        assertEquals(AppResult.Failure(AppError.Unknown()), useCase().first())
    }

    @Test
    fun `a favourite failure is propagated while signed in`() = runTest {
        auth.state.value = loggedIn
        favourites.failWith = AppError.Unknown()

        assertEquals(AppResult.Failure(AppError.Unknown()), useCase().first())
    }
}
