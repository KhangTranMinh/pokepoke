package com.khangtm.pokepoke.feature.auth.impl.presentation.login

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.khangtm.pokepoke.ui.designsystem.PokeTheme

/** Sample states shared by the previews and the screenshot tests. */
internal object LoginSamples {
    val empty = LoginUiState()
    val filled = LoginUiState(username = "admin", password = "secret")
    val passwordVisible = filled.copy(isPasswordVisible = true)
    val invalidCredentials = filled.copy(showInvalidCredentials = true)
    val submitting = filled.copy(isSubmitting = true)
}

internal class LoginStateProvider : PreviewParameterProvider<LoginUiState> {
    override val values = sequenceOf(
        LoginSamples.empty,
        LoginSamples.filled,
        LoginSamples.passwordVisible,
        LoginSamples.invalidCredentials,
        LoginSamples.submitting,
    )
}

@PreviewLightDark
@Composable
private fun LoginScreenPreview(@PreviewParameter(LoginStateProvider::class) state: LoginUiState) {
    PokeTheme { LoginScreen(state = state, onAction = {}, snackbarHostState = remember { SnackbarHostState() }) }
}
