package com.khangtm.pokepoke.feature.profile.impl.presentation.sessions

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.feature.auth.api.DeviceSession
import com.khangtm.pokepoke.ui.designsystem.PokeTheme

/** Sample states shared by the previews and the screenshot tests. */
internal object SessionsSamples {
    /** 2026-01-02 03:04 UTC. */
    private const val BASE = 1_767_323_040_000L

    val thisDevice = DeviceSession("s1", "Google Pixel 9", BASE - 86_400_000L, BASE, isCurrent = true)
    val otherDevice = DeviceSession("s2", "Samsung SM-S918B", BASE - 864_000_000L, BASE - 7_200_000L, isCurrent = false)

    val loading = SessionsUiState()
    val items = SessionsUiState(content = SessionsContent.Items(listOf(thisDevice, otherDevice)))
    val revoking = items.copy(revokingId = otherDevice.id)
    val confirmRevoke = items.copy(confirmRevoke = otherDevice)
    val error = SessionsUiState(content = SessionsContent.Error(AppError.NoConnection))
    val empty = SessionsUiState(content = SessionsContent.Empty)
}

internal class SessionsStateProvider : PreviewParameterProvider<SessionsUiState> {
    override val values = sequenceOf(
        SessionsSamples.loading,
        SessionsSamples.items,
        SessionsSamples.revoking,
        SessionsSamples.confirmRevoke,
        SessionsSamples.error,
        SessionsSamples.empty,
    )
}

@PreviewLightDark
@Composable
private fun SessionsScreenPreview(@PreviewParameter(SessionsStateProvider::class) state: SessionsUiState) {
    PokeTheme { SessionsScreen(state = state, onAction = {}, snackbarHostState = remember { SnackbarHostState() }) }
}
