package com.khangtm.pokepoke.feature.profile.impl.navigation

import com.khangtm.pokepoke.core.deeplink.DeepLinkHandler
import com.khangtm.pokepoke.core.deeplink.DeepLinkPattern
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.feature.profile.api.ProfileNavKey
import com.khangtm.pokepoke.feature.profile.api.SessionsNavKey

private val MePattern = DeepLinkPattern("me")
private val SessionsPattern = DeepLinkPattern("me/sessions")

/**
 * `pokepoke://me` opens the Me tab; `pokepoke://me/sessions` opens the signed-in devices above it (deeplinks.md section 2).
 * The second one needs a login: the auth interceptor handles the `RequiresAuth` key.
 */
internal val ProfileDeepLinkHandler = DeepLinkHandler { link ->
    when {
        MePattern.match(link) != null -> NavRequest.ResetTo(listOf(ProfileNavKey))
        SessionsPattern.match(link) != null -> NavRequest.ResetTo(listOf(ProfileNavKey, SessionsNavKey))
        else -> null
    }
}
