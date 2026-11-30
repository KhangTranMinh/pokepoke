package com.khangtm.pokepoke.feature.favourite.impl.presentation.favourite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
        message = (state as? FavouriteUiState.Content)?.message,
        snackbarHostState = snackbarHostState,
        onShown = { onAction(FavouriteUiAction.MessageShown) },
    )

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { PokeTopAppBar(title = stringResource(R.string.favourite_title)) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (state) {
                FavouriteUiState.Loading -> LoadingState()
                FavouriteUiState.LoggedOut -> EmptyState(
                    title = stringResource(R.string.favourite_login_title),
                    icon = PokeIcons.Lock,
                    actionText = stringResource(R.string.favourite_login_action),
                    onAction = { onAction(FavouriteUiAction.Login) },
                )
                FavouriteUiState.Empty -> EmptyState(
                    title = stringResource(R.string.favourite_empty_title),
                    message = stringResource(R.string.favourite_empty_message),
                    icon = PokeIcons.Favourite,
                )
                is FavouriteUiState.Content -> FavouriteGrid(state.items, onAction)
                is FavouriteUiState.Error -> ErrorState(
                    error = state.error,
                    onRetry = { onAction(FavouriteUiAction.Retry) },
                )
            }
        }
    }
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
                imageUrl = pokemon.imageUrl,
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
