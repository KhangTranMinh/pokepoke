package com.khangtm.pokepoke.feature.home.impl.navigation

import com.khangtm.pokepoke.core.deeplink.DeepLinkHandler
import com.khangtm.pokepoke.core.deeplink.DeepLinkPattern
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.feature.home.api.HomeNavKey

private val HomePatterns = listOf(DeepLinkPattern(""), DeepLinkPattern("home"))

/** `pokepoke://` (no segments) and `pokepoke://home` open the Home tab (deeplinks.md §2). */
internal val HomeDeepLinkHandler = DeepLinkHandler { link ->
    if (HomePatterns.any { it.match(link) != null }) NavRequest.ResetTo(listOf(HomeNavKey)) else null
}
