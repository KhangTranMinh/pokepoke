package com.khangtm.pokepoke.feature.auth.impl.navigation

import com.khangtm.pokepoke.core.navigation.EntryProviderInstaller
import com.khangtm.pokepoke.feature.auth.api.LoginNavKey
import com.khangtm.pokepoke.feature.auth.impl.presentation.login.LoginRoute

internal val AuthEntryInstaller = EntryProviderInstaller { scope ->
    scope.entry<LoginNavKey> { key -> LoginRoute(pending = key.pending) }
}
