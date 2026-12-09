package com.khangtm.pokepoke.feature.push.impl.permission

import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.testing.MainDispatcherRule
import com.khangtm.pokepoke.feature.push.impl.domain.MarkNotificationPermissionAskedUseCase
import com.khangtm.pokepoke.feature.push.impl.domain.ShouldRequestNotificationPermissionUseCase
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PushPermissionViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private var answer: AppResult<Boolean> = AppResult.Success(true)
    private val evaluated = mutableListOf<Pair<Boolean, Boolean>>()
    private var markCalls = 0
    private val shouldRequest = ShouldRequestNotificationPermissionUseCase { visible, granted ->
        evaluated += visible to granted
        answer
    }
    private val markAsked = MarkNotificationPermissionAskedUseCase {
        markCalls++
        AppResult.Success(Unit)
    }

    private fun viewModel() = PushPermissionViewModel(shouldRequest, markAsked)

    @Test
    fun `starts without a request`() {
        assertFalse(viewModel().uiState.value.isRequesting)
    }

    @Test
    fun `requests when the use case says so`() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(PushPermissionUiAction.Evaluate(isNavigationBarVisible = true, isGranted = false))
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isRequesting)
        assertEquals(listOf(true to false), evaluated)
        assertEquals(0, markCalls)
    }

    @Test
    fun `does not request when the use case says no`() = runTest {
        answer = AppResult.Success(false)
        val viewModel = viewModel()

        viewModel.onAction(PushPermissionUiAction.Evaluate(isNavigationBarVisible = false, isGranted = false))
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isRequesting)
    }

    @Test
    fun `does not request when the use case fails`() = runTest {
        answer = AppResult.Failure(AppError.Unknown())
        val viewModel = viewModel()

        viewModel.onAction(PushPermissionUiAction.Evaluate(isNavigationBarVisible = true, isGranted = false))
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isRequesting)
    }

    @Test
    fun `evaluating again while the dialog is up does nothing`() = runTest {
        val viewModel = viewModel()
        viewModel.onAction(PushPermissionUiAction.Evaluate(true, false))
        advanceUntilIdle()

        viewModel.onAction(PushPermissionUiAction.Evaluate(true, false))
        advanceUntilIdle()

        assertEquals(1, evaluated.size)
    }

    @Test
    fun `the answer is recorded and the request ends`() = runTest {
        val viewModel = viewModel()
        viewModel.onAction(PushPermissionUiAction.Evaluate(true, false))
        advanceUntilIdle()

        viewModel.onAction(PushPermissionUiAction.Answered)
        advanceUntilIdle()

        assertEquals(1, markCalls)
        assertFalse(viewModel.uiState.value.isRequesting)
    }
}
