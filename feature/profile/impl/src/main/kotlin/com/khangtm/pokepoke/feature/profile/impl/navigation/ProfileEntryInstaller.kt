package com.khangtm.pokepoke.feature.profile.impl.navigation

import com.khangtm.pokepoke.core.navigation.EntryProviderInstaller
import com.khangtm.pokepoke.feature.profile.api.ProfileNavKey
import com.khangtm.pokepoke.feature.profile.api.SessionsNavKey
import com.khangtm.pokepoke.feature.profile.impl.presentation.profile.ProfileRoute
import com.khangtm.pokepoke.feature.profile.impl.presentation.sessions.SessionsRoute

internal val ProfileEntryInstaller = EntryProviderInstaller { scope ->
    scope.entry<ProfileNavKey> { ProfileRoute() }
    scope.entry<SessionsNavKey> { SessionsRoute() }
}
