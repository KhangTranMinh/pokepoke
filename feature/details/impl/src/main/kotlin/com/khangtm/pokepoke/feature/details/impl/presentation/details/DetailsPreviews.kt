package com.khangtm.pokepoke.feature.details.impl.presentation.details

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.khangtm.pokepoke.business.domain.pokemon.EvolutionStage
import com.khangtm.pokepoke.business.domain.pokemon.PokemonDetail
import com.khangtm.pokepoke.business.domain.pokemon.EvolutionCondition
import com.khangtm.pokepoke.business.domain.pokemon.EvolutionTrigger
import com.khangtm.pokepoke.business.domain.pokemon.PokemonAbility
import com.khangtm.pokepoke.business.domain.pokemon.PokemonStat
import com.khangtm.pokepoke.business.domain.pokemon.PokemonSummary
import com.khangtm.pokepoke.business.domain.pokemon.PokemonType
import com.khangtm.pokepoke.business.domain.pokemon.StatType
import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.ui.common.LoadState
import com.khangtm.pokepoke.ui.designsystem.PokeTheme

/** Sample states shared by the previews and the screenshot tests. */
internal object DetailsSamples {
    // Empty image urls keep previews and screenshots free of network access.
    private fun pokemon(id: Int, name: String) = PokemonSummary(id, name, "", "")

    private val stats = listOf(
        PokemonStat(StatType.HP, 60),
        PokemonStat(StatType.ATTACK, 62),
        PokemonStat(StatType.DEFENSE, 63),
        PokemonStat(StatType.SPECIAL_ATTACK, 80),
        PokemonStat(StatType.SPECIAL_DEFENSE, 80),
        PokemonStat(StatType.SPEED, 60),
    )

    private fun level(minLevel: Int) = EvolutionCondition(EvolutionTrigger.LEVEL_UP, minLevel, null)

    private fun stage(pokemon: PokemonSummary, condition: EvolutionCondition?, vararg next: EvolutionStage) =
        EvolutionStage(pokemon, condition, next.toList())

    /** Middle of a three-stage chain with two types and a hidden ability. */
    val ivysaur = PokemonDetail(
        summary = pokemon(2, "ivysaur"),
        heightDecimeters = 10,
        weightHectograms = 130,
        baseExperience = 142,
        types = listOf(PokemonType.GRASS, PokemonType.POISON),
        abilities = listOf(PokemonAbility("overgrow", false), PokemonAbility("chlorophyll", true)),
        stats = stats,
        evolutionChain = stage(
            pokemon(1, "bulbasaur"), null,
            stage(pokemon(2, "ivysaur"), level(16), stage(pokemon(3, "venusaur"), level(32))),
        ),
    )

    /** One type, no base experience, three evolutions in branches (item, trade, special). */
    val eevee = PokemonDetail(
        summary = pokemon(133, "eevee"),
        heightDecimeters = 3,
        weightHectograms = 65,
        baseExperience = null,
        types = listOf(PokemonType.NORMAL),
        abilities = listOf(PokemonAbility("run-away", false), PokemonAbility("adaptability", false)),
        stats = stats,
        evolutionChain = stage(
            pokemon(133, "eevee"), null,
            stage(pokemon(134, "vaporeon"), EvolutionCondition(EvolutionTrigger.USE_ITEM, null, "water-stone")),
            stage(pokemon(135, "jolteon"), EvolutionCondition(EvolutionTrigger.TRADE, null, null)),
            stage(pokemon(196, "espeon"), EvolutionCondition(EvolutionTrigger.OTHER, null, null)),
        ),
    )

    /** A Pokémon that does not evolve. */
    val single = ivysaur.copy(
        summary = pokemon(132, "ditto"),
        evolutionChain = stage(pokemon(132, "ditto"), null),
    )

    val loading = DetailsUiState()
    val error = DetailsUiState(content = LoadState.Error(AppError.NoConnection))
    val content = DetailsUiState(content = LoadState.Content(ivysaur, isOffline = false))
    val favourite = content.copy(isFavourite = true)
    val offline = DetailsUiState(content = LoadState.Content(eevee, isOffline = true))
    val noEvolution = DetailsUiState(content = LoadState.Content(single, isOffline = false))
}

internal class DetailsStateProvider : PreviewParameterProvider<DetailsUiState> {
    override val values = sequenceOf(
        DetailsSamples.loading,
        DetailsSamples.error,
        DetailsSamples.content,
        DetailsSamples.favourite,
        DetailsSamples.offline,
        DetailsSamples.noEvolution,
    )
}

@PreviewLightDark
@Composable
private fun DetailsScreenPreview(@PreviewParameter(DetailsStateProvider::class) state: DetailsUiState) {
    PokeTheme { DetailsScreen(state = state, onAction = {}, snackbarHostState = remember { SnackbarHostState() }) }
}
