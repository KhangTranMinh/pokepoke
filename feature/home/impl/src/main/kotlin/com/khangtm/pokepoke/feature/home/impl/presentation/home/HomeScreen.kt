package com.khangtm.pokepoke.feature.home.impl.presentation.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.khangtm.pokepoke.business.domain.pokemon.PokemonFormat
import com.khangtm.pokepoke.business.domain.pokemon.PokemonSummary
import com.khangtm.pokepoke.ui.common.EmptyState
import com.khangtm.pokepoke.ui.common.ErrorState
import com.khangtm.pokepoke.ui.common.LoadMoreFooter
import com.khangtm.pokepoke.ui.common.LoadingState
import com.khangtm.pokepoke.ui.common.MediaCard
import com.khangtm.pokepoke.ui.common.MessageEffect
import com.khangtm.pokepoke.ui.common.OfflineBanner
import com.khangtm.pokepoke.ui.designsystem.PokeIcons
import com.khangtm.pokepoke.ui.designsystem.PokeSearchField
import com.khangtm.pokepoke.ui.designsystem.PokeSizes
import com.khangtm.pokepoke.ui.designsystem.PokeSpacing
import com.khangtm.pokepoke.ui.translation.R

/** The list asks for the next page when the last visible item is within this many items of the end. */
private const val PREFETCH_DISTANCE = 6

@Composable
internal fun HomeScreen(
    state: HomeUiState,
    onAction: (HomeUiAction) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    MessageEffect(
        message = state.message,
        snackbarHostState = snackbarHostState,
        onShown = { onAction(HomeUiAction.MessageShown) },
    )
    BackHandler(enabled = state.search.isActive) { onAction(HomeUiAction.ClearSearch) }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PokeSearchField(
                query = state.search.query,
                onQueryChange = { onAction(HomeUiAction.QueryChanged(it)) },
                onSearch = { onAction(HomeUiAction.SubmitSearch) },
                onClear = { onAction(HomeUiAction.ClearSearch) },
                placeholder = stringResource(R.string.home_search_hint),
                modifier = Modifier.fillMaxWidth().padding(PokeSpacing.lg),
            )
            if (state.isOffline || state.search.isOfflineResult) OfflineBanner()
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (state.search.isActive) {
                    SearchContent(state.search, onAction)
                } else {
                    ListContent(state, onAction)
                }
            }
        }
    }
}

@Composable
private fun SearchContent(search: SearchUiState, onAction: (HomeUiAction) -> Unit) {
    when (val result = search.result) {
        SearchResult.Idle, SearchResult.Loading -> LoadingState()
        is SearchResult.Found -> LazyVerticalGrid(
            columns = GridCells.Adaptive(PokeSizes.gridMinCellWidth),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = PokeSpacing.lg, vertical = PokeSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(PokeSpacing.md),
            verticalArrangement = Arrangement.spacedBy(PokeSpacing.md),
        ) {
            items(result.items, key = { it.id }) { pokemon ->
                PokemonCard(pokemon, onClick = { onAction(HomeUiAction.OpenDetails(pokemon.id)) })
            }
        }
        SearchResult.NotFound -> EmptyState(
            title = stringResource(R.string.home_search_not_found, search.query.trim()),
            icon = PokeIcons.Pokeball,
        )
        is SearchResult.Error -> ErrorState(error = result.error, onRetry = { onAction(HomeUiAction.SubmitSearch) })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListContent(state: HomeUiState, onAction: (HomeUiAction) -> Unit) {
    when (val load = state.initialLoad) {
        InitialLoad.Loading -> LoadingState()
        is InitialLoad.Error -> ErrorState(error = load.error, onRetry = { onAction(HomeUiAction.Retry) })
        InitialLoad.Done -> PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onAction(HomeUiAction.Refresh) },
            modifier = Modifier.fillMaxSize(),
        ) {
            val gridState = rememberLazyGridState()
            ReachEndEffect(gridState, itemCount = state.items.size, onReachEnd = { onAction(HomeUiAction.ReachEnd) })
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(PokeSizes.gridMinCellWidth),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = PokeSpacing.lg, vertical = PokeSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(PokeSpacing.md),
                verticalArrangement = Arrangement.spacedBy(PokeSpacing.md),
            ) {
                items(state.items, key = { it.id }) { pokemon ->
                    PokemonCard(pokemon, onClick = { onAction(HomeUiAction.OpenDetails(pokemon.id)) })
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    LoadMoreFooter(state.loadMore, onRetry = { onAction(HomeUiAction.RetryLoadMore) })
                }
            }
        }
    }
}

@Composable
private fun ReachEndEffect(gridState: LazyGridState, itemCount: Int, onReachEnd: () -> Unit) {
    val nearEnd by remember(gridState, itemCount) {
        derivedStateOf {
            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            itemCount > 0 && last >= itemCount - PREFETCH_DISTANCE
        }
    }
    LaunchedEffect(nearEnd, itemCount) { if (nearEnd) onReachEnd() }
}

@Composable
private fun PokemonCard(pokemon: PokemonSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    MediaCard(
        title = PokemonFormat.displayName(pokemon.name),
        overline = PokemonFormat.displayId(pokemon.id),
        imageUrl = pokemon.thumbnailUrl,
        onClick = onClick,
        modifier = modifier,
    )
}

/** Shown in the detail pane of the list-detail layout while nothing is selected (screens.md §1.3). */
@Composable
internal fun DetailPlaceholder(modifier: Modifier = Modifier) {
    EmptyState(
        title = stringResource(R.string.home_detail_placeholder),
        modifier = modifier,
        icon = PokeIcons.Pokeball,
    )
}
