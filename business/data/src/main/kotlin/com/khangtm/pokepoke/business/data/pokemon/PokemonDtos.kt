package com.khangtm.pokepoke.business.data.pokemon

import kotlinx.serialization.Serializable

/** Backend `PokemonItem`. The backend's `types` are not used by the app (Details has the full list). */
@Serializable
internal data class PokemonItemDto(
    val id: Int,
    val name: String,
    val imageUrl: String,
    val thumbnailUrl: String,
)

@Serializable
internal data class PokemonListDto(val total: Int, val items: List<PokemonItemDto>)

@Serializable
internal data class PokemonSearchDto(val items: List<PokemonItemDto>)

@Serializable
internal data class PokemonDetailDto(
    val id: Int,
    val name: String,
    val imageUrl: String,
    val thumbnailUrl: String,
    val heightDecimeters: Int,
    val weightHectograms: Int,
    val baseExperience: Int? = null,
    val types: List<String>,
    val abilities: List<AbilityDto>,
    val stats: List<StatDto>,
    val evolutionChain: EvolutionNodeDto,
)

@Serializable
internal data class AbilityDto(val name: String, val isHidden: Boolean)

@Serializable
internal data class StatDto(val name: String, val baseValue: Int)

/** Recursive evolution tree; [condition] is null at the root. */
@Serializable
internal data class EvolutionNodeDto(
    val pokemon: PokemonItemDto,
    val condition: EvolutionConditionDto? = null,
    val evolvesTo: List<EvolutionNodeDto> = emptyList(),
)

@Serializable
internal data class EvolutionConditionDto(
    val trigger: String,
    val minLevel: Int? = null,
    val item: String? = null,
)
