package com.khangtm.pokepoke.feature.favourite.impl.presentation.favourite

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.khangtm.pokepoke.business.domain.pokemon.PokemonSummary
import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.ui.designsystem.PokeTheme

/** Sample states shared by the previews and the screenshot tests. */
internal object FavouriteSamples {
    // Empty image urls keep previews and screenshots free of network access.
    private fun pokemon(id: Int, name: String) = PokemonSummary(id, name, "", "")

    val items = listOf(
        pokemon(25, "pikachu"), pokemon(6, "charizard"), pokemon(1, "bulbasaur"), pokemon(7, "squirtle"),
        pokemon(133, "eevee"), pokemon(150, "mewtwo"),
    )

    val loading = FavouriteUiState(FavouriteContent.Loading)
    val loggedOut = FavouriteUiState(FavouriteContent.LoggedOut)
    val empty = FavouriteUiState(FavouriteContent.Empty)
    val content = FavouriteUiState(FavouriteContent.Items(items))
    val error = FavouriteUiState(FavouriteContent.Error(AppError.NoConnection))

    /** Cached list shown while the last refresh found no network (T25d). */
    val offline = FavouriteUiState(FavouriteContent.Items(items), isOffline = true)

    /** Cached list while the server's list is being fetched (pull-to-refresh / on entering the tab). */
    val refreshing = FavouriteUiState(FavouriteContent.Items(items), isRefreshing = true)
}

internal class FavouriteStateProvider : PreviewParameterProvider<FavouriteUiState> {
    override val values = sequenceOf(
        FavouriteSamples.loading,
        FavouriteSamples.loggedOut,
        FavouriteSamples.empty,
        FavouriteSamples.content,
        FavouriteSamples.error,
        FavouriteSamples.offline,
        FavouriteSamples.refreshing,
    )
}

@PreviewLightDark
@Composable
private fun FavouriteScreenPreview(@PreviewParameter(FavouriteStateProvider::class) state: FavouriteUiState) {
    PokeTheme { FavouriteScreen(state = state, onAction = {}, snackbarHostState = remember { SnackbarHostState() }) }
}
