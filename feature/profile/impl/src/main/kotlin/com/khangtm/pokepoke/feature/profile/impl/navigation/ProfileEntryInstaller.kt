package com.khangtm.pokepoke.feature.profile.impl.navigation

import com.khangtm.pokepoke.core.navigation.EntryProviderInstaller
import com.khangtm.pokepoke.feature.profile.api.ProfileNavKey
import com.khangtm.pokepoke.feature.profile.impl.presentation.profile.ProfileRoute

internal val ProfileEntryInstaller = EntryProviderInstaller { scope ->
    scope.entry<ProfileNavKey> { ProfileRoute() }
}
