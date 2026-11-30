package com.khangtm.pokepoke.feature.details.impl.presentation.details

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.khangtm.pokepoke.business.domain.pokemon.PokemonType
import com.khangtm.pokepoke.business.domain.pokemon.StatType
import com.khangtm.pokepoke.ui.translation.R

/** Brand colors of the Pokémon types (screens.md §5.3); they do not change with the theme. */
internal fun PokemonType.color(): Color = when (this) {
    PokemonType.NORMAL -> Color(0xFFA8A77A)
    PokemonType.FIRE -> Color(0xFFEE8130)
    PokemonType.WATER -> Color(0xFF6390F0)
    PokemonType.ELECTRIC -> Color(0xFFF7D02C)
    PokemonType.GRASS -> Color(0xFF7AC74C)
    PokemonType.ICE -> Color(0xFF96D9D6)
    PokemonType.FIGHTING -> Color(0xFFC22E28)
    PokemonType.POISON -> Color(0xFFA33EA1)
    PokemonType.GROUND -> Color(0xFFE2BF65)
    PokemonType.FLYING -> Color(0xFFA98FF3)
    PokemonType.PSYCHIC -> Color(0xFFF95587)
    PokemonType.BUG -> Color(0xFFA6B91A)
    PokemonType.ROCK -> Color(0xFFB6A136)
    PokemonType.GHOST -> Color(0xFF735797)
    PokemonType.DRAGON -> Color(0xFF6F35FC)
    PokemonType.DARK -> Color(0xFF705746)
    PokemonType.STEEL -> Color(0xFFB7B7CE)
    PokemonType.FAIRY -> Color(0xFFD685AD)
    PokemonType.UNKNOWN -> Color(0xFF68A090)
}

/** White on dark colors, black on light ones. */
internal fun Color.contentColor(): Color = if (luminance() < 0.5f) Color.White else Color.Black

@StringRes
internal fun PokemonType.labelRes(): Int = when (this) {
    PokemonType.NORMAL -> R.string.details_type_normal
    PokemonType.FIRE -> R.string.details_type_fire
    PokemonType.WATER -> R.string.details_type_water
    PokemonType.ELECTRIC -> R.string.details_type_electric
    PokemonType.GRASS -> R.string.details_type_grass
    PokemonType.ICE -> R.string.details_type_ice
    PokemonType.FIGHTING -> R.string.details_type_fighting
    PokemonType.POISON -> R.string.details_type_poison
    PokemonType.GROUND -> R.string.details_type_ground
    PokemonType.FLYING -> R.string.details_type_flying
    PokemonType.PSYCHIC -> R.string.details_type_psychic
    PokemonType.BUG -> R.string.details_type_bug
    PokemonType.ROCK -> R.string.details_type_rock
    PokemonType.GHOST -> R.string.details_type_ghost
    PokemonType.DRAGON -> R.string.details_type_dragon
    PokemonType.DARK -> R.string.details_type_dark
    PokemonType.STEEL -> R.string.details_type_steel
    PokemonType.FAIRY -> R.string.details_type_fairy
    PokemonType.UNKNOWN -> R.string.details_type_unknown
}

@StringRes
internal fun StatType.labelRes(): Int = when (this) {
    StatType.HP -> R.string.details_stat_hp
    StatType.ATTACK -> R.string.details_stat_attack
    StatType.DEFENSE -> R.string.details_stat_defense
    StatType.SPECIAL_ATTACK -> R.string.details_stat_special_attack
    StatType.SPECIAL_DEFENSE -> R.string.details_stat_special_defense
    StatType.SPEED -> R.string.details_stat_speed
    StatType.UNKNOWN -> R.string.details_stat_unknown
}
