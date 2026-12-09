package com.khangtm.pokepoke.feature.main.api

import androidx.compose.runtime.Composable

/**
 * Extension point of the app shell (docs/design/contracts.md §6, screens.md §1.2): a feature contributes one with
 * Hilt `@IntoSet` and `MainShell` composes every effect next to the navigation bar. An effect draws nothing of its own;
 * it is for behavior that belongs to "the app is showing its main screens", such as asking a runtime permission.
 */
interface ShellEffect {
    /** [isNavigationBarVisible] is true while the bottom bar / rail is shown (a tab is the root and the top is not full screen). */
    @Composable
    fun Content(isNavigationBarVisible: Boolean)
}
