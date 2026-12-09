package com.khangtm.pokepoke.feature.push.impl.domain

import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.storage.api.FakeKeyValueStoreFactory
import com.khangtm.pokepoke.feature.push.impl.data.PushPermissionRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PushPermissionUseCasesTest {

    private val factory = FakeKeyValueStoreFactory()
    private val store = factory.create(PushPermissionRepositoryImpl.STORE_NAME)
    private val repository = PushPermissionRepositoryImpl(factory)
    private val shouldRequest = ShouldRequestNotificationPermissionUseCaseImpl(repository)
    private val markAsked = MarkNotificationPermissionAskedUseCaseImpl(repository)

    @Test
    fun `asks when the bar is visible, not granted and never asked`() = runTest {
        assertEquals(AppResult.Success(true), shouldRequest(isNavigationBarVisible = true, isGranted = false))
    }

    @Test
    fun `does not ask while the bar is hidden (onboarding, Login)`() = runTest {
        assertEquals(AppResult.Success(false), shouldRequest(isNavigationBarVisible = false, isGranted = false))
    }

    @Test
    fun `does not ask when already granted`() = runTest {
        assertEquals(AppResult.Success(false), shouldRequest(isNavigationBarVisible = true, isGranted = true))
    }

    @Test
    fun `does not ask again once marked as asked`() = runTest {
        assertEquals(AppResult.Success(Unit), markAsked())

        assertEquals(AppResult.Success(false), shouldRequest(isNavigationBarVisible = true, isGranted = false))
        assertEquals(true, store.observeBoolean(PushPermissionRepositoryImpl.KEY_ASKED).first())
    }

    @Test
    fun `a reading failure is a failure, not an ask`() = runTest {
        val cause = IllegalStateException("disk")
        store.failWith = cause

        assertEquals(AppResult.Failure(AppError.Unknown(cause)), shouldRequest(isNavigationBarVisible = true, isGranted = false))
    }

    @Test
    fun `a writing failure is a failure`() = runTest {
        store.failWith = IllegalStateException("disk full")

        assertTrue(markAsked() is AppResult.Failure)
    }
}
