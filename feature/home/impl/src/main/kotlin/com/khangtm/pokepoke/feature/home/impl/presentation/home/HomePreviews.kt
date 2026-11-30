package com.khangtm.pokepoke.feature.home.impl.presentation.home

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.khangtm.pokepoke.business.domain.pokemon.PokemonSummary
import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.ui.common.LoadMoreState
import com.khangtm.pokepoke.ui.designsystem.PokeTheme

/** Sample states shared by the previews and the screenshot tests. */
internal object HomeSamples {
    // `imageUrl = null` keeps previews and screenshots free of network access.
    private fun pokemon(id: Int, name: String) = PokemonSummary(id, name, "")

    val items = listOf(
        pokemon(1, "bulbasaur"), pokemon(2, "ivysaur"), pokemon(3, "venusaur"), pokemon(4, "charmander"),
        pokemon(5, "charmeleon"), pokemon(6, "charizard"), pokemon(7, "squirtle"), pokemon(8, "wartortle"),
    )
    val pikachu = pokemon(25, "pikachu")

    val loading = HomeUiState()
    val content = HomeUiState(items = items, initialLoad = InitialLoad.Done)
    val offline = content.copy(isOffline = true)
    val initialError = HomeUiState(initialLoad = InitialLoad.Error(AppError.NoConnection))
    val loadingMore = content.copy(loadMore = LoadMoreState.Loading)
    val loadMoreError = content.copy(loadMore = LoadMoreState.Error(AppError.NoConnection))
    val endReached = content.copy(loadMore = LoadMoreState.EndReached)
    val searchLoading = content.copy(search = SearchUiState("pikachu", true, SearchResult.Loading))
    val searchFound = content.copy(search = SearchUiState("pikachu", true, SearchResult.Found(pikachu, false)))
    val searchNotFound = content.copy(search = SearchUiState("pikachuu", true, SearchResult.NotFound))
    val searchError = content.copy(search = SearchUiState("pikachu", true, SearchResult.Error(AppError.NoConnection)))
}

internal class HomeStateProvider : PreviewParameterProvider<HomeUiState> {
    override val values = sequenceOf(
        HomeSamples.loading,
        HomeSamples.content,
        HomeSamples.offline,
        HomeSamples.initialError,
        HomeSamples.loadMoreError,
        HomeSamples.searchFound,
        HomeSamples.searchNotFound,
    )
}

@PreviewLightDark
@Composable
private fun HomeScreenPreview(@PreviewParameter(HomeStateProvider::class) state: HomeUiState) {
    PokeTheme { HomeScreen(state = state, onAction = {}, snackbarHostState = remember { SnackbarHostState() }) }
}
