package com.khangtm.pokepoke.feature.push.impl.permission

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.khangtm.pokepoke.feature.main.api.ShellEffect

/** The push feature's [ShellEffect]: asks `POST_NOTIFICATIONS` once, on Android 13+ (docs/design/screens.md §1.2). */
internal object PushPermissionShellEffect : ShellEffect {
    @Composable
    override fun Content(isNavigationBarVisible: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) PushPermissionEffect(isNavigationBarVisible)
    }
}

/** Route of the effect: the only place that knows the system permission. It draws nothing. */
@Composable
internal fun PushPermissionEffect(
    isNavigationBarVisible: Boolean,
    viewModel: PushPermissionViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.onAction(PushPermissionUiAction.Answered)
    }

    LaunchedEffect(isNavigationBarVisible) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        viewModel.onAction(PushPermissionUiAction.Evaluate(isNavigationBarVisible, granted))
    }
    LaunchedEffect(state.isRequesting) {
        if (state.isRequesting) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
