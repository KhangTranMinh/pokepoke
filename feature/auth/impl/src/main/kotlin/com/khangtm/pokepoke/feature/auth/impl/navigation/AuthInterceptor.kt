package com.khangtm.pokepoke.feature.auth.impl.navigation

import androidx.navigation3.runtime.NavKey
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.navigation.InterceptResult
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.core.navigation.NavigationInterceptor
import com.khangtm.pokepoke.core.navigation.RequiresAuth
import com.khangtm.pokepoke.feature.auth.api.AuthState
import com.khangtm.pokepoke.feature.auth.api.LoginNavKey
import com.khangtm.pokepoke.feature.auth.api.ObserveAuthStateUseCase
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * Sends a signed-out user to login when a request needs a [RequiresAuth] key, carrying the request as `pending`.
 * A storage error counts as signed out: it is safer to ask for login than to open protected content.
 */
internal class AuthInterceptor @Inject constructor(
    private val observeAuthState: ObserveAuthStateUseCase,
) : NavigationInterceptor {

    override val priority: Int = PRIORITY

    override suspend fun intercept(request: NavRequest, currentStack: List<NavKey>): InterceptResult {
        val firstProtected = request.keys().indexOfFirst { it is RequiresAuth }
        if (firstProtected < 0) return InterceptResult.Proceed
        val loggedIn = (observeAuthState().first() as? AppResult.Success)?.value is AuthState.LoggedIn
        if (loggedIn) return InterceptResult.Proceed
        val login = LoginNavKey(pending = request)
        return InterceptResult.Redirect(
            when (request) {
                is NavRequest.Push, is NavRequest.ReplaceTop -> NavRequest.Push(login)
                is NavRequest.ResetTo -> NavRequest.ResetTo(request.keys.take(firstProtected) + login)
            },
        )
    }

    private fun NavRequest.keys(): List<NavKey> = when (this) {
        is NavRequest.Push -> listOf(key)
        is NavRequest.ReplaceTop -> listOf(key)
        is NavRequest.ResetTo -> keys
    }

    internal companion object {
        const val PRIORITY = 100
    }
}
