package com.khangtm.pokepoke.feature.details.api

import androidx.navigation3.runtime.NavKey
import com.khangtm.pokepoke.core.navigation.RequiresAuth

/** Details of one Pokémon. Needs a signed-in user (the auth interceptor sends the others to the login screen). */
data class DetailsNavKey(val pokemonId: Int) : NavKey, RequiresAuth
