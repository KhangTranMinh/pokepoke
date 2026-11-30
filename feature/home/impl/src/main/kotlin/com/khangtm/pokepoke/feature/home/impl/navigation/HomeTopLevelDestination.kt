package com.khangtm.pokepoke.feature.home.impl.navigation

import androidx.navigation3.runtime.NavKey
import com.khangtm.pokepoke.core.navigation.TopLevelDestination
import com.khangtm.pokepoke.feature.home.api.HomeNavKey
import com.khangtm.pokepoke.ui.designsystem.PokeIcons
import com.khangtm.pokepoke.ui.translation.R

/** The Home tab, first in the bar. */
internal object HomeTopLevelDestination : TopLevelDestination {
    override val key: NavKey = HomeNavKey
    override val order: Int = 0
    override val label: Int = R.string.home_tab
    override val icon = PokeIcons.Home
    override val selectedIcon = PokeIcons.HomeSelected
}
