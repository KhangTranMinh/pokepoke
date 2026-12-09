package com.khangtm.pokepoke.feature.auth.impl.navigation

import androidx.navigation3.runtime.NavKey
import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.navigation.InterceptResult
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.core.navigation.RequiresAuth
import com.khangtm.pokepoke.core.navigation.TestNavKey
import com.khangtm.pokepoke.feature.auth.api.AuthState
import com.khangtm.pokepoke.feature.auth.api.LoginNavKey
import com.khangtm.pokepoke.feature.auth.api.ObserveAuthStateUseCase
import com.khangtm.pokepoke.feature.auth.api.Session
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AuthInterceptorTest {

    private data class ProtectedKey(val id: Int) : NavKey, RequiresAuth

    private val open = TestNavKey(1)
    private val locked = ProtectedKey(2)

    private fun interceptor(state: AppResult<AuthState>) =
        AuthInterceptor(ObserveAuthStateUseCase { flowOf(state) })

    private val loggedOut = AppResult.Success(AuthState.LoggedOut)
    private val loggedIn = AppResult.Success(AuthState.LoggedIn(Session("u1", "ash@example.com", "Ash", 1L)))

    @Test
    fun `runs after the onboarding interceptor`() {
        assertEquals(100, interceptor(loggedOut).priority)
    }

    @Test
    fun `a request without a protected key proceeds without asking`() = runTest {
        val interceptor = AuthInterceptor { error("must not be asked") }

        listOf(
            NavRequest.Push(open),
            NavRequest.ReplaceTop(open),
            NavRequest.ResetTo(listOf(open, TestNavKey(3))),
        ).forEach {
            assertEquals(InterceptResult.Proceed, interceptor.intercept(it, currentStack = emptyList()))
        }
    }

    @Test
    fun `signed in proceeds`() = runTest {
        listOf(
            NavRequest.Push(locked),
            NavRequest.ReplaceTop(locked),
            NavRequest.ResetTo(listOf(open, locked)),
        ).forEach {
            assertEquals(InterceptResult.Proceed, interceptor(loggedIn).intercept(it, currentStack = listOf(open)))
        }
    }

    @Test
    fun `signed out push is redirected to a pushed login carrying the request`() = runTest {
        val request = NavRequest.Push(locked)

        val result = interceptor(loggedOut).intercept(request, currentStack = listOf(open))

        assertEquals(InterceptResult.Redirect(NavRequest.Push(LoginNavKey(pending = request))), result)
    }

    @Test
    fun `signed out replace-top is redirected to a pushed login carrying the request`() = runTest {
        val request = NavRequest.ReplaceTop(locked)

        val result = interceptor(loggedOut).intercept(request, currentStack = listOf(open))

        assertEquals(InterceptResult.Redirect(NavRequest.Push(LoginNavKey(pending = request))), result)
    }

    @Test
    fun `signed out reset-to keeps the keys before the first protected one`() = runTest {
        val request = NavRequest.ResetTo(listOf(open, locked, ProtectedKey(3)))

        val result = interceptor(loggedOut).intercept(request, currentStack = emptyList())

        assertEquals(
            InterceptResult.Redirect(NavRequest.ResetTo(listOf(open, LoginNavKey(pending = request)))),
            result,
        )
    }

    @Test
    fun `signed out reset-to starting with a protected key leaves only login`() = runTest {
        val request = NavRequest.ResetTo(listOf(locked))

        val result = interceptor(loggedOut).intercept(request, currentStack = emptyList())

        assertEquals(
            InterceptResult.Redirect(NavRequest.ResetTo(listOf(LoginNavKey(pending = request)))),
            result,
        )
    }

    @Test
    fun `an auth state failure counts as signed out`() = runTest {
        val request = NavRequest.Push(locked)

        val result = interceptor(AppResult.Failure(AppError.Unknown())).intercept(request, currentStack = emptyList())

        assertEquals(InterceptResult.Redirect(NavRequest.Push(LoginNavKey(pending = request))), result)
    }
}
