package com.khangtm.pokepoke.feature.profile.impl.navigation

import com.khangtm.pokepoke.core.deeplink.DeepLink
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.feature.profile.api.ProfileNavKey
import com.khangtm.pokepoke.feature.profile.api.SessionsNavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProfileDeepLinkHandlerTest {

    private fun handle(vararg segments: String) =
        ProfileDeepLinkHandler.handle(DeepLink(segments.toList(), emptyMap()))

    @Test
    fun `me opens the profile tab in any case`() {
        val expected = NavRequest.ResetTo(listOf(ProfileNavKey))

        assertEquals(expected, handle("me"))
        assertEquals(expected, handle("ME"))
    }

    @Test
    fun `me sessions opens the signed-in devices above the profile tab`() {
        val expected = NavRequest.ResetTo(listOf(ProfileNavKey, SessionsNavKey))

        assertEquals(expected, handle("me", "sessions"))
        assertEquals(expected, handle("ME", "Sessions"))
    }

    @Test
    fun `other links are not handled`() {
        assertNull(handle())
        assertNull(handle("home"))
        assertNull(handle("me", "extra"))
        assertNull(handle("me", "sessions", "extra"))
        assertNull(handle("sessions"))
    }
}
