package com.khangtm.pokepoke.debugtool.deeplink

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.khangtm.pokepoke.debugtool.DebugScaffold
import com.khangtm.pokepoke.debugtool.R
import com.khangtm.pokepoke.ui.designsystem.PokePrimaryButton
import com.khangtm.pokepoke.ui.designsystem.PokeSecondaryButton
import com.khangtm.pokepoke.ui.designsystem.PokeSpacing
import com.khangtm.pokepoke.ui.designsystem.PokeTextField

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DeeplinkScreen(
    state: DeeplinkUiState,
    onAction: (DeeplinkUiAction) -> Unit,
    onOpen: (String) -> Unit,
    onSendNotification: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DebugScaffold(stringResource(R.string.debugtool_home_deeplink), onBack = onBack, modifier = modifier) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(PokeSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(PokeSpacing.md),
        ) {
            PokeTextField(
                value = state.uri,
                onValueChange = { onAction(DeeplinkUiAction.UriChanged(it)) },
                label = stringResource(R.string.debugtool_deeplink_uri),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(stringResource(R.string.debugtool_deeplink_samples), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(PokeSpacing.sm)) {
                state.samples.forEach { sample ->
                    SuggestionChip(onClick = { onAction(DeeplinkUiAction.UriChanged(sample)) }, label = { Text(sample) })
                }
            }
            PokePrimaryButton(
                stringResource(R.string.debugtool_deeplink_open),
                onClick = { onOpen(state.uri.trim()) },
                enabled = state.uri.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
            PokeSecondaryButton(
                stringResource(R.string.debugtool_deeplink_notify),
                onClick = onSendNotification,
                enabled = state.uri.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.notificationDenied) {
                Text(
                    stringResource(R.string.debugtool_deeplink_notification_denied),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
