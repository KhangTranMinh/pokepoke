package com.khangtm.pokepoke.feature.profile.impl.navigation

import com.khangtm.pokepoke.core.deeplink.DeepLinkHandler
import com.khangtm.pokepoke.core.deeplink.DeepLinkPattern
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.feature.profile.api.ProfileNavKey

private val MePattern = DeepLinkPattern("me")

/** `pokepoke://me` opens the Me tab (deeplinks.md section 2). */
internal val ProfileDeepLinkHandler = DeepLinkHandler { link ->
    if (MePattern.match(link) != null) NavRequest.ResetTo(listOf(ProfileNavKey)) else null
}
