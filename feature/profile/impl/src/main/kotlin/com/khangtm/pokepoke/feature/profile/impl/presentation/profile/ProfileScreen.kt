package com.khangtm.pokepoke.feature.profile.impl.presentation.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import com.khangtm.pokepoke.feature.auth.api.AuthState
import com.khangtm.pokepoke.feature.auth.api.Session
import com.khangtm.pokepoke.feature.profile.impl.domain.AppLanguage
import com.khangtm.pokepoke.ui.common.EmptyState
import com.khangtm.pokepoke.ui.common.LoadingState
import com.khangtm.pokepoke.ui.common.MessageEffect
import com.khangtm.pokepoke.ui.designsystem.PokeDialog
import com.khangtm.pokepoke.ui.designsystem.PokeIcons
import com.khangtm.pokepoke.ui.designsystem.PokeListItem
import com.khangtm.pokepoke.ui.designsystem.PokeRadioDialog
import com.khangtm.pokepoke.ui.designsystem.PokeSecondaryButton
import com.khangtm.pokepoke.ui.designsystem.PokeSizes
import com.khangtm.pokepoke.ui.designsystem.PokeSpacing
import com.khangtm.pokepoke.ui.designsystem.PokeTopAppBar
import com.khangtm.pokepoke.ui.translation.R
import java.text.DateFormat
import java.util.Date

private val AccountHeight = 72.dp
private val AvatarSize = 72.dp

@Composable
internal fun ProfileScreen(
    state: ProfileUiState,
    onAction: (ProfileUiAction) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    MessageEffect(
        message = state.message,
        snackbarHostState = snackbarHostState,
        onShown = { onAction(ProfileUiAction.MessageShown) },
    )

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { PokeTopAppBar(title = stringResource(R.string.profile_title)) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = PokeSizes.maxContentWidth).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(PokeSpacing.xs),
            ) {
                item(key = "account") { Account(state.auth, onAction) }
                if (state.auth is AuthState.LoggedIn) {
                    item(key = "sessions") {
                        PokeListItem(
                            headline = stringResource(R.string.profile_sessions_title),
                            leadingIcon = PokeIcons.Lock,
                            trailing = { Icon(PokeIcons.Forward, contentDescription = null) },
                            onClick = { onAction(ProfileUiAction.OpenSessions) },
                        )
                    }
                }
                item(key = "language") {
                    PokeListItem(
                        headline = stringResource(R.string.profile_language),
                        supporting = languageName(state.language),
                        leadingIcon = PokeIcons.Language,
                        onClick = { onAction(ProfileUiAction.OpenLanguagePicker) },
                    )
                }
                item(key = "version") {
                    PokeListItem(
                        headline = stringResource(R.string.profile_version),
                        supporting = state.appVersion,
                        leadingIcon = PokeIcons.Info,
                    )
                }
                if (state.auth is AuthState.LoggedIn) {
                    item(key = "logout") {
                        PokeSecondaryButton(
                            text = stringResource(R.string.profile_logout),
                            onClick = { onAction(ProfileUiAction.Logout) },
                            modifier = Modifier.padding(horizontal = PokeSpacing.lg, vertical = PokeSpacing.sm),
                            contentColor = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }

    if (state.showLanguagePicker) {
        PokeRadioDialog(
            title = stringResource(R.string.profile_language),
            options = AppLanguage.entries,
            selected = state.language,
            label = { languageName(it) },
            onSelect = { onAction(ProfileUiAction.SelectLanguage(it)) },
            onDismiss = { onAction(ProfileUiAction.DismissLanguagePicker) },
        )
    }
    if (state.showLogoutConfirm) {
        PokeDialog(
            title = stringResource(R.string.profile_logout_confirm_title),
            text = stringResource(R.string.profile_logout_confirm_message),
            confirmText = stringResource(R.string.profile_logout),
            onConfirm = { onAction(ProfileUiAction.ConfirmLogout) },
            dismissText = stringResource(R.string.designsystem_cancel),
            onDismiss = { onAction(ProfileUiAction.DismissLogout) },
        )
    }
}

@Composable
private fun Account(auth: AuthState?, onAction: (ProfileUiAction) -> Unit) {
    when (auth) {
        null -> Box(Modifier.fillMaxWidth().height(AccountHeight)) { LoadingState() }
        AuthState.LoggedOut -> EmptyState(
            title = stringResource(R.string.profile_login_title),
            modifier = Modifier.fillMaxWidth(),
            icon = PokeIcons.Profile,
            actionText = stringResource(R.string.profile_login_action),
            onAction = { onAction(ProfileUiAction.Login) },
        )
        is AuthState.LoggedIn -> SignedIn(auth.session)
    }
}

@Composable
private fun SignedIn(session: Session) {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0]
    val loggedInAt = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale)
        .format(Date(session.loggedInAtEpochMillis))
    Column(
        modifier = Modifier.fillMaxWidth().padding(PokeSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PokeSpacing.xs),
    ) {
        Box(
            modifier = Modifier.size(AvatarSize).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = session.displayName.take(1).uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Text(text = session.displayName, style = MaterialTheme.typography.titleLarge)
        Text(
            text = session.email,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.profile_logged_in_at, loggedInAt),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun languageName(language: AppLanguage): String = stringResource(
    when (language) {
        AppLanguage.SYSTEM -> R.string.profile_language_system
        AppLanguage.ENGLISH -> R.string.profile_language_en
        AppLanguage.VIETNAMESE -> R.string.profile_language_vi
    },
)
