package com.khangtm.pokepoke.feature.auth.impl.presentation.login

import androidx.activity.compose.LocalActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.feature.auth.impl.google.GoogleIdTokenResult
import com.khangtm.pokepoke.feature.auth.impl.google.GoogleIdTokenSource
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.launch

/** How the route reaches [GoogleIdTokenSource]: the ViewModel must not know it (it needs an Activity). */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface LoginEntryPoint {
    fun googleIdTokenSource(): GoogleIdTokenSource
}

@Composable
internal fun LoginRoute(
    pending: NavRequest?,
    modifier: Modifier = Modifier,
    viewModel: LoginViewModel = hiltViewModel<LoginViewModel, LoginViewModel.Factory>(
        creationCallback = { it.create(pending) },
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    val tokenSource = remember(context) {
        EntryPointAccessors.fromApplication(context.applicationContext, LoginEntryPoint::class.java).googleIdTokenSource()
    }
    LoginScreen(
        state = state,
        onAction = { action ->
            viewModel.onAction(action)
            if (action == LoginUiAction.GoogleClicked && !state.isSubmitting) {
                scope.launch {
                    val result = activity?.let { tokenSource.request(it) } ?: GoogleIdTokenResult.Failed
                    viewModel.onAction(result.toAction())
                }
            }
        },
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

private fun GoogleIdTokenResult.toAction(): LoginUiAction = when (this) {
    is GoogleIdTokenResult.Token -> LoginUiAction.GoogleTokenReceived(idToken)
    GoogleIdTokenResult.Cancelled -> LoginUiAction.GoogleCancelled
    GoogleIdTokenResult.NoAccount -> LoginUiAction.GoogleNoAccount
    GoogleIdTokenResult.Failed -> LoginUiAction.GoogleFailed
}
