package com.khangtm.pokepoke.feature.profile.impl.navigation

import androidx.navigation3.runtime.NavKey
import com.khangtm.pokepoke.core.navigation.TopLevelDestination
import com.khangtm.pokepoke.feature.profile.api.ProfileNavKey
import com.khangtm.pokepoke.ui.designsystem.PokeIcons
import com.khangtm.pokepoke.ui.translation.R

/** The Me tab, third in the bar. */
internal object ProfileTopLevelDestination : TopLevelDestination {
    override val key: NavKey = ProfileNavKey
    override val order: Int = 2
    override val label: Int = R.string.profile_tab
    override val icon = PokeIcons.Profile
    override val selectedIcon = PokeIcons.ProfileSelected
}
