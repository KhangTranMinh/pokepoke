package com.khangtm.pokepoke.feature.details.impl.navigation

import com.khangtm.pokepoke.core.deeplink.DeepLinkHandler
import com.khangtm.pokepoke.core.deeplink.DeepLinkPattern
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.feature.details.api.DetailsNavKey
import com.khangtm.pokepoke.feature.home.api.HomeNavKey

private val PokemonPattern = DeepLinkPattern("pokemon/{id}")

/** `pokepoke://pokemon/25` opens Details above Home; an id that is not a positive integer is not handled (deeplinks.md §2). */
internal val DetailsDeepLinkHandler = DeepLinkHandler { link ->
    val id = PokemonPattern.match(link)?.get("id")?.toIntOrNull()
    if (id != null && id > 0) NavRequest.ResetTo(listOf(HomeNavKey, DetailsNavKey(id))) else null
}
