package com.khangtm.pokepoke.feature.details.impl.presentation.details

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.khangtm.pokepoke.business.domain.pokemon.EvolutionCondition
import com.khangtm.pokepoke.business.domain.pokemon.EvolutionStage
import com.khangtm.pokepoke.business.domain.pokemon.EvolutionTrigger
import com.khangtm.pokepoke.business.domain.pokemon.PokemonDetail
import com.khangtm.pokepoke.business.domain.pokemon.PokemonFormat
import com.khangtm.pokepoke.ui.common.ErrorState
import com.khangtm.pokepoke.ui.common.LoadState
import com.khangtm.pokepoke.ui.common.LoadingState
import com.khangtm.pokepoke.ui.common.MessageEffect
import com.khangtm.pokepoke.ui.common.OfflineBanner
import com.khangtm.pokepoke.ui.common.RemoteImage
import com.khangtm.pokepoke.ui.designsystem.PokeCard
import com.khangtm.pokepoke.ui.designsystem.PokeChip
import com.khangtm.pokepoke.ui.designsystem.PokeIcons
import com.khangtm.pokepoke.ui.designsystem.PokeSizes
import com.khangtm.pokepoke.ui.designsystem.PokeSpacing
import com.khangtm.pokepoke.ui.designsystem.PokeTopAppBar
import com.khangtm.pokepoke.ui.translation.R

/** Width from which About / Abilities / Stats are laid out in two columns. */
private val WideBreakpoint = 600.dp
private const val MAX_STAT = 255f
private val StatLabelWidth = 120.dp
private val StatValueWidth = 40.dp
private val EvolutionImageSize = 64.dp
private val EvolutionIndent = 24.dp
private val HeaderAlpha = 0.2f
private val CurrentStageBorder = 2.dp

@Composable
internal fun DetailsScreen(
    state: DetailsUiState,
    onAction: (DetailsUiAction) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    MessageEffect(
        message = state.message,
        snackbarHostState = snackbarHostState,
        onShown = { onAction(DetailsUiAction.MessageShown) },
    )

    val content = state.content
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PokeTopAppBar(
                title = (content as? LoadState.Content)?.data?.summary?.name?.let(PokemonFormat::displayName).orEmpty(),
                onBack = { onAction(DetailsUiAction.Back) },
                actions = {
                    // Only once the Pokémon is loaded: toggling an id that was never loaded has nothing to show.
                    if (content is LoadState.Content) {
                        FavouriteButton(state.isFavourite) { onAction(DetailsUiAction.ToggleFavourite) }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (content) {
                LoadState.Loading -> LoadingState()
                is LoadState.Error -> ErrorState(error = content.error, onRetry = { onAction(DetailsUiAction.Retry) })
                is LoadState.Content -> DetailsContent(content.data, content.isOffline, onAction)
            }
        }
    }
}

@Composable
private fun FavouriteButton(isFavourite: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = if (isFavourite) PokeIcons.FavouriteSelected else PokeIcons.Favourite,
            contentDescription = stringResource(
                if (isFavourite) R.string.details_remove_favourite else R.string.details_add_favourite,
            ),
            tint = if (isFavourite) MaterialTheme.colorScheme.primary else LocalContentColor.current,
        )
    }
}

@Composable
private fun DetailsContent(
    detail: PokemonDetail,
    isOffline: Boolean,
    onAction: (DetailsUiAction) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= WideBreakpoint
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(PokeSpacing.lg),
        ) {
            if (isOffline) item { OfflineBanner() }
            item { Header(detail) }
            if (wide) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = PokeSpacing.lg),
                        horizontalArrangement = Arrangement.spacedBy(PokeSpacing.lg),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PokeSpacing.lg)) {
                            AboutSection(detail)
                            AbilitiesSection(detail)
                        }
                        Column(Modifier.weight(1f)) { StatsSection(detail) }
                    }
                }
            } else {
                item { Box(Modifier.padding(horizontal = PokeSpacing.lg)) { AboutSection(detail) } }
                item { Box(Modifier.padding(horizontal = PokeSpacing.lg)) { AbilitiesSection(detail) } }
                item { Box(Modifier.padding(horizontal = PokeSpacing.lg)) { StatsSection(detail) } }
            }
            item {
                Box(Modifier.padding(horizontal = PokeSpacing.lg)) {
                    EvolutionSection(detail.evolutionChain, detail.summary.id) {
                        onAction(DetailsUiAction.OpenEvolution(it))
                    }
                }
            }
            item { Box(Modifier.size(PokeSpacing.lg)) }
        }
    }
}

@Composable
private fun Header(detail: PokemonDetail) {
    val base = detail.types.firstOrNull()?.color() ?: MaterialTheme.colorScheme.surfaceContainer
    val shape = MaterialTheme.shapes.extraLarge.copy(topStart = CornerSize(0.dp), topEnd = CornerSize(0.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(base.copy(alpha = HeaderAlpha))
            .padding(PokeSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PokeSpacing.xs),
    ) {
        RemoteImage(
            url = detail.summary.imageUrl,
            contentDescription = null,
            modifier = Modifier.size(PokeSizes.detailImage),
        )
        Text(
            text = PokemonFormat.displayId(detail.summary.id),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = PokemonFormat.displayName(detail.summary.name),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(PokeSpacing.sm)) {
            detail.types.forEach { type ->
                val color = type.color()
                PokeChip(
                    text = stringResource(type.labelRes()),
                    containerColor = color,
                    contentColor = color.contentColor(),
                )
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PokeSpacing.sm)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
private fun AboutSection(detail: PokemonDetail) {
    Section(stringResource(R.string.details_section_about)) {
        PokeCard(onClick = null, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(PokeSpacing.lg)) {
                AboutItem(
                    label = stringResource(R.string.details_height),
                    value = stringResource(R.string.details_height_value, detail.heightDecimeters / 10f),
                    modifier = Modifier.weight(1f),
                )
                AboutItem(
                    label = stringResource(R.string.details_weight),
                    value = stringResource(R.string.details_weight_value, detail.weightHectograms / 10f),
                    modifier = Modifier.weight(1f),
                )
                AboutItem(
                    label = stringResource(R.string.details_base_exp),
                    value = detail.baseExperience?.toString() ?: NO_VALUE,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Placeholder for a missing number; not a translatable word. */
private const val NO_VALUE = "—"

@Composable
private fun AboutItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleMedium)
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AbilitiesSection(detail: PokemonDetail) {
    Section(stringResource(R.string.details_section_abilities)) {
        PokeCard(onClick = null, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(PokeSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(PokeSpacing.sm),
            ) {
                detail.abilities.forEach { ability ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(PokeSpacing.sm)) {
                        Text(text = PokemonFormat.displayName(ability.name), style = MaterialTheme.typography.bodyLarge)
                        if (ability.isHidden) {
                            PokeChip(
                                text = stringResource(R.string.details_hidden_ability),
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsSection(detail: PokemonDetail) {
    Section(stringResource(R.string.details_section_stats)) {
        PokeCard(onClick = null, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(PokeSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(PokeSpacing.sm),
            ) {
                detail.stats.forEach { stat ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(stat.type.labelRes()),
                            modifier = Modifier.width(StatLabelWidth),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stat.baseValue.toString(),
                            modifier = Modifier.width(StatValueWidth),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        LinearProgressIndicator(
                            progress = { stat.baseValue / MAX_STAT },
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EvolutionSection(root: EvolutionStage, currentId: Int, onOpen: (Int) -> Unit) {
    Section(stringResource(R.string.details_section_evolution)) {
        if (root.evolvesTo.isEmpty()) {
            Text(
                text = stringResource(R.string.details_no_evolution),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            EvolutionNode(root, currentId, depth = 0, onOpen = onOpen)
        }
    }
}

/** A stage, then each of its evolutions below it (branches stack vertically, indented by depth). */
@Composable
private fun EvolutionNode(stage: EvolutionStage, currentId: Int, depth: Int, onOpen: (Int) -> Unit) {
    Column(
        modifier = Modifier.padding(start = EvolutionIndent * depth.coerceAtMost(MAX_INDENT_DEPTH)),
        verticalArrangement = Arrangement.spacedBy(PokeSpacing.sm),
    ) {
        EvolutionStageCard(stage, isCurrent = stage.pokemon.id == currentId, onOpen = onOpen)
        stage.evolvesTo.forEach { next ->
            Row(
                modifier = Modifier.padding(start = PokeSpacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PokeSpacing.sm),
            ) {
                Icon(
                    imageVector = PokeIcons.Forward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = next.condition.text(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            EvolutionNode(next, currentId, depth + 1, onOpen)
        }
    }
}

private const val MAX_INDENT_DEPTH = 3

@Composable
private fun EvolutionStageCard(stage: EvolutionStage, isCurrent: Boolean, onOpen: (Int) -> Unit) {
    val shape = MaterialTheme.shapes.large
    val border = if (isCurrent) Modifier.border(CurrentStageBorder, MaterialTheme.colorScheme.primary, shape) else Modifier
    PokeCard(onClick = { onOpen(stage.pokemon.id) }, modifier = border) {
        Row(
            modifier = Modifier.padding(PokeSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PokeSpacing.md),
        ) {
            RemoteImage(
                url = stage.pokemon.thumbnailUrl,
                contentDescription = null,
                modifier = Modifier.size(EvolutionImageSize),
            )
            Column(Modifier.padding(end = PokeSpacing.md)) {
                Text(
                    text = PokemonFormat.displayId(stage.pokemon.id),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = PokemonFormat.displayName(stage.pokemon.name),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun EvolutionCondition?.text(): String {
    val level = this?.minLevel
    val item = this?.item
    return when {
        this == null -> stringResource(R.string.details_evo_other)
        trigger == EvolutionTrigger.LEVEL_UP && level != null -> stringResource(R.string.details_evo_level, level)
        trigger == EvolutionTrigger.USE_ITEM && item != null ->
            stringResource(R.string.details_evo_item, PokemonFormat.displayName(item))
        trigger == EvolutionTrigger.TRADE -> stringResource(R.string.details_evo_trade)
        else -> stringResource(R.string.details_evo_other)
    }
}
