package com.khangtm.pokepoke.feature.details.impl.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import com.khangtm.pokepoke.core.navigation.EntryProviderInstaller
import com.khangtm.pokepoke.feature.details.api.DetailsNavKey
import com.khangtm.pokepoke.feature.details.impl.presentation.details.DetailsRoute

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal val DetailsEntryInstaller = EntryProviderInstaller { scope ->
    scope.entry<DetailsNavKey>(metadata = ListDetailSceneStrategy.detailPane()) { key ->
        DetailsRoute(pokemonId = key.pokemonId)
    }
}
