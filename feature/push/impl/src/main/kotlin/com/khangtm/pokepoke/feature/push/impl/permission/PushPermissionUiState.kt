package com.khangtm.pokepoke.feature.push.impl.permission

internal data class PushPermissionUiState(
    /** True from the decision to ask until the user answered: the Composable shows the system dialog while it is true. */
    val isRequesting: Boolean = false,
)

internal sealed interface PushPermissionUiAction {
    /** The shell state changed (or the effect entered the composition): [isGranted] is read from the system by the Composable. */
    data class Evaluate(val isNavigationBarVisible: Boolean, val isGranted: Boolean) : PushPermissionUiAction

    /** The system dialog was answered (granted or denied). */
    data object Answered : PushPermissionUiAction
}
