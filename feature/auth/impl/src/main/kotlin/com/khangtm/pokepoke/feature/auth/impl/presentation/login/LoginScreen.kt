package com.khangtm.pokepoke.feature.auth.impl.presentation.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.khangtm.pokepoke.ui.common.MessageEffect
import com.khangtm.pokepoke.ui.designsystem.PokeIcons
import com.khangtm.pokepoke.ui.designsystem.PokePrimaryButton
import com.khangtm.pokepoke.ui.designsystem.PokeSizes
import com.khangtm.pokepoke.ui.designsystem.PokeSpacing
import com.khangtm.pokepoke.ui.designsystem.PokeTextField
import com.khangtm.pokepoke.ui.designsystem.PokeTopAppBar
import com.khangtm.pokepoke.ui.translation.R

private val LogoSize = 72.dp

@Composable
internal fun LoginScreen(
    state: LoginUiState,
    onAction: (LoginUiAction) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    MessageEffect(
        message = state.message,
        snackbarHostState = snackbarHostState,
        onShown = { onAction(LoginUiAction.MessageShown) },
    )
    val focusManager = LocalFocusManager.current

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            PokeTopAppBar(
                title = "",
                onBack = { onAction(LoginUiAction.Close) },
                navigationIcon = PokeIcons.Close,
                navigationContentDescription = stringResource(R.string.auth_close),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PokeSpacing.xl, vertical = PokeSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = PokeSizes.maxContentWidth).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(PokeSpacing.lg),
            ) {
                Icon(
                    imageVector = PokeIcons.Pokeball,
                    contentDescription = null,
                    modifier = Modifier.size(LogoSize),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.auth_title),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.auth_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(PokeSpacing.sm))
                PokeTextField(
                    value = state.username,
                    onValueChange = { onAction(LoginUiAction.UsernameChanged(it)) },
                    label = stringResource(R.string.auth_username),
                    modifier = Modifier.fillMaxWidth(),
                    isError = state.showInvalidCredentials,
                    imeAction = ImeAction.Next,
                    onImeAction = { focusManager.moveFocus(FocusDirection.Next) },
                )
                PokeTextField(
                    value = state.password,
                    onValueChange = { onAction(LoginUiAction.PasswordChanged(it)) },
                    label = stringResource(R.string.auth_password),
                    modifier = Modifier.fillMaxWidth(),
                    isPassword = true,
                    isPasswordVisible = state.isPasswordVisible,
                    onTogglePasswordVisibility = { onAction(LoginUiAction.TogglePasswordVisibility) },
                    isError = state.showInvalidCredentials,
                    supportingText = if (state.showInvalidCredentials) {
                        stringResource(R.string.auth_invalid_credentials)
                    } else {
                        null
                    },
                    imeAction = ImeAction.Done,
                    onImeAction = { onAction(LoginUiAction.Submit) },
                )
                PokePrimaryButton(
                    text = stringResource(R.string.auth_sign_in),
                    onClick = { onAction(LoginUiAction.Submit) },
                    enabled = state.canSubmit,
                    loading = state.isSubmitting,
                )
            }
        }
    }
}
