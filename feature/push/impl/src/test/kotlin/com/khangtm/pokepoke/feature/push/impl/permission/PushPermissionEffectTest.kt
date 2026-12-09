package com.khangtm.pokepoke.feature.push.impl.permission

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.feature.push.impl.domain.MarkNotificationPermissionAskedUseCase
import com.khangtm.pokepoke.feature.push.impl.domain.ShouldRequestNotificationPermissionUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class PushPermissionEffectTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var markCalls = 0
    private val evaluated = mutableListOf<Pair<Boolean, Boolean>>()
    // Same rule as the real use case, without storage: asks while the bar is visible and nothing was marked.
    private val shouldRequest = ShouldRequestNotificationPermissionUseCase { visible, granted ->
        evaluated += visible to granted
        AppResult.Success(visible && !granted && markCalls == 0)
    }
    private val markAsked = MarkNotificationPermissionAskedUseCase {
        markCalls++
        AppResult.Success(Unit)
    }

    private fun request() = shadowOf(compose.activity).lastRequestedPermission

    @Test
    fun `asks for the permission once the bar is visible and records the answer`() {
        val visible = mutableStateOf(false)
        val viewModel = PushPermissionViewModel(shouldRequest, markAsked)
        compose.setContent { PushPermissionEffect(visible.value, viewModel) }
        compose.waitForIdle()
        assertNull(request())

        visible.value = true
        compose.waitForIdle()
        val asked = checkNotNull(request())
        assertEquals(listOf(Manifest.permission.POST_NOTIFICATIONS), asked.requestedPermissions.toList())
        assertEquals(listOf(false to false, true to false), evaluated)

        compose.runOnUiThread {
            compose.activity.onRequestPermissionsResult(
                asked.requestCode,
                asked.requestedPermissions,
                intArrayOf(PackageManager.PERMISSION_DENIED),
            )
        }
        compose.waitForIdle()
        assertEquals(1, markCalls)
    }

    @Test
    fun `does not ask when the permission is already granted`() {
        shadowOf(compose.activity.application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val viewModel = PushPermissionViewModel(shouldRequest, markAsked)

        compose.setContent { PushPermissionEffect(true, viewModel) }
        compose.waitForIdle()

        assertNull(request())
        assertEquals(listOf(true to true), evaluated)
        assertNotNull(viewModel.uiState.value)
    }
}
