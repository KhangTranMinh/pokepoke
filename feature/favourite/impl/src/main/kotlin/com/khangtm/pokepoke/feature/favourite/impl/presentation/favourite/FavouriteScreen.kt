package com.khangtm.pokepoke.feature.favourite.impl.presentation.favourite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.khangtm.pokepoke.business.domain.pokemon.PokemonFormat
import com.khangtm.pokepoke.business.domain.pokemon.PokemonSummary
import com.khangtm.pokepoke.ui.common.EmptyState
import com.khangtm.pokepoke.ui.common.ErrorState
import com.khangtm.pokepoke.ui.common.LoadingState
import com.khangtm.pokepoke.ui.common.MediaCard
import com.khangtm.pokepoke.ui.common.MessageEffect
import com.khangtm.pokepoke.ui.common.OfflineBanner
import com.khangtm.pokepoke.ui.designsystem.PokeIcons
import com.khangtm.pokepoke.ui.designsystem.PokeSizes
import com.khangtm.pokepoke.ui.designsystem.PokeSpacing
import com.khangtm.pokepoke.ui.designsystem.PokeTopAppBar
import com.khangtm.pokepoke.ui.translation.R

@Composable
internal fun FavouriteScreen(
    state: FavouriteUiState,
    onAction: (FavouriteUiAction) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    MessageEffect(
        message = state.message,
        snackbarHostState = snackbarHostState,
        onShown = { onAction(FavouriteUiAction.MessageShown) },
    )

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { PokeTopAppBar(title = stringResource(R.string.favourite_title)) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.isOffline) OfflineBanner()
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (val content = state.content) {
                    FavouriteContent.Loading -> LoadingState()
                    FavouriteContent.LoggedOut -> EmptyState(
                        title = stringResource(R.string.favourite_login_title),
                        icon = PokeIcons.Lock,
                        actionText = stringResource(R.string.favourite_login_action),
                        onAction = { onAction(FavouriteUiAction.Login) },
                    )
                    FavouriteContent.Empty -> PullToRefresh(state, onAction) {
                        // A lazy list, so the pull gesture has something to scroll even though nothing is shown.
                        LazyColumn(Modifier.fillMaxSize()) {
                            item {
                                EmptyState(
                                    title = stringResource(R.string.favourite_empty_title),
                                    message = stringResource(R.string.favourite_empty_message),
                                    modifier = Modifier.fillParentMaxSize(),
                                    icon = PokeIcons.Favourite,
                                )
                            }
                        }
                    }
                    is FavouriteContent.Items -> PullToRefresh(state, onAction) { FavouriteGrid(content.items, onAction) }
                    is FavouriteContent.Error -> ErrorState(
                        error = content.error,
                        onRetry = { onAction(FavouriteUiAction.Retry) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PullToRefresh(
    state: FavouriteUiState,
    onAction: (FavouriteUiAction) -> Unit,
    content: @Composable () -> Unit,
) {
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { onAction(FavouriteUiAction.Refresh) },
        modifier = Modifier.fillMaxSize(),
    ) { content() }
}

@Composable
private fun FavouriteGrid(items: List<PokemonSummary>, onAction: (FavouriteUiAction) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(PokeSizes.gridMinCellWidth),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = PokeSpacing.lg, vertical = PokeSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(PokeSpacing.md),
        verticalArrangement = Arrangement.spacedBy(PokeSpacing.md),
    ) {
        items(items, key = { it.id }) { pokemon ->
            MediaCard(
                title = PokemonFormat.displayName(pokemon.name),
                overline = PokemonFormat.displayId(pokemon.id),
                imageUrl = pokemon.thumbnailUrl,
                onClick = { onAction(FavouriteUiAction.OpenDetails(pokemon.id)) },
                action = {
                    IconButton(onClick = { onAction(FavouriteUiAction.Remove(pokemon.id)) }) {
                        Icon(
                            imageVector = PokeIcons.Delete,
                            contentDescription = stringResource(R.string.favourite_remove),
                        )
                    }
                },
            )
        }
    }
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
