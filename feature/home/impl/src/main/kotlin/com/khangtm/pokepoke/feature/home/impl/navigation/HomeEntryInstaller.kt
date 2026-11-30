package com.khangtm.pokepoke.feature.home.impl.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import com.khangtm.pokepoke.core.navigation.EntryProviderInstaller
import com.khangtm.pokepoke.feature.home.api.HomeNavKey
import com.khangtm.pokepoke.feature.home.impl.presentation.home.DetailPlaceholder
import com.khangtm.pokepoke.feature.home.impl.presentation.home.HomeRoute

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal val HomeEntryInstaller = EntryProviderInstaller { scope ->
    scope.entry<HomeNavKey>(
        metadata = ListDetailSceneStrategy.listPane(detailPlaceholder = { DetailPlaceholder() }),
    ) { HomeRoute() }
}
