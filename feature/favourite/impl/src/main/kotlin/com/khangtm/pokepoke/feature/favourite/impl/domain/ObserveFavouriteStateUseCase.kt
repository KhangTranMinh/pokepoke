package com.khangtm.pokepoke.feature.favourite.impl.domain

import com.khangtm.pokepoke.business.domain.favourite.FavouritePokemon
import com.khangtm.pokepoke.business.domain.favourite.ObserveFavouritePokemonUseCase
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.feature.auth.api.AuthState
import com.khangtm.pokepoke.feature.auth.api.ObserveAuthStateUseCase
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** What the Favourites tab shows: nothing while signed out, the favourites (newest first) while signed in. */
internal sealed interface FavouriteState {
    data object LoggedOut : FavouriteState
    data class Items(val items: List<FavouritePokemon>) : FavouriteState
}

/** Joins the sign-in state with the favourites; a failure at any step is a `Failure`. */
internal fun interface ObserveFavouriteStateUseCase {
    operator fun invoke(): Flow<AppResult<FavouriteState>>
}

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveFavouriteStateUseCaseImpl @Inject constructor(
    private val observeAuthState: ObserveAuthStateUseCase,
    private val observeFavouritePokemon: ObserveFavouritePokemonUseCase,
) : ObserveFavouriteStateUseCase {

    override fun invoke(): Flow<AppResult<FavouriteState>> = observeAuthState().flatMapLatest { auth ->
        when (auth) {
            is AppResult.Failure -> flowOf(AppResult.Failure(auth.error))
            is AppResult.Success -> when (auth.value) {
                AuthState.LoggedOut -> flowOf(AppResult.Success(FavouriteState.LoggedOut))
                is AuthState.LoggedIn -> observeFavouritePokemon().map { result ->
                    when (result) {
                        is AppResult.Success -> AppResult.Success(FavouriteState.Items(result.value))
                        is AppResult.Failure -> AppResult.Failure(result.error)
                    }
                }
            }
        }
    }
}
