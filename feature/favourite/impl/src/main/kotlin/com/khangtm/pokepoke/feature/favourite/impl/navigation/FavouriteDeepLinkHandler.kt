package com.khangtm.pokepoke.feature.favourite.impl.navigation

import com.khangtm.pokepoke.core.deeplink.DeepLinkHandler
import com.khangtm.pokepoke.core.deeplink.DeepLinkPattern
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.feature.favourite.api.FavouriteNavKey

private val FavouritePattern = DeepLinkPattern("favourite")

/** `pokepoke://favourite` opens the Favourites tab (deeplinks.md §2). */
internal val FavouriteDeepLinkHandler = DeepLinkHandler { link ->
    if (FavouritePattern.match(link) != null) NavRequest.ResetTo(listOf(FavouriteNavKey)) else null
}
