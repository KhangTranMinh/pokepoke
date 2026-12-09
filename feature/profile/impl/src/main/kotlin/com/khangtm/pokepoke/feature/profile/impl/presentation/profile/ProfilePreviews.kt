package com.khangtm.pokepoke.feature.profile.impl.presentation.profile

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.khangtm.pokepoke.feature.auth.api.AuthState
import com.khangtm.pokepoke.feature.auth.api.Session
import com.khangtm.pokepoke.feature.profile.impl.domain.AppLanguage
import com.khangtm.pokepoke.ui.designsystem.PokeTheme

/** Sample states shared by the previews and the screenshot tests. */
internal object ProfileSamples {
    /** 2026-01-02 03:04 UTC. */
    const val LOGGED_IN_AT = 1_767_323_040_000L

    private val base = ProfileUiState(appVersion = "1.0.0 (1)")

    val loading = base
    val loggedIn = base.copy(auth = AuthState.LoggedIn(Session("0190d0f2-1", "ash@example.com", "Ash Ketchum", LOGGED_IN_AT)))
    val loggedOut = base.copy(auth = AuthState.LoggedOut)
    val languageDialog = loggedIn.copy(language = AppLanguage.VIETNAMESE, showLanguagePicker = true)
    val logoutDialog = loggedIn.copy(showLogoutConfirm = true)
}

internal class ProfileStateProvider : PreviewParameterProvider<ProfileUiState> {
    override val values = sequenceOf(
        ProfileSamples.loading,
        ProfileSamples.loggedIn,
        ProfileSamples.loggedOut,
        ProfileSamples.languageDialog,
        ProfileSamples.logoutDialog,
    )
}

@PreviewLightDark
@Composable
private fun ProfileScreenPreview(@PreviewParameter(ProfileStateProvider::class) state: ProfileUiState) {
    PokeTheme { ProfileScreen(state = state, onAction = {}, snackbarHostState = remember { SnackbarHostState() }) }
}
