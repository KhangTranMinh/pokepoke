package com.khangtm.pokepoke.feature.home.impl.navigation

import com.khangtm.pokepoke.core.deeplink.DeepLink
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.feature.home.api.HomeNavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeDeepLinkHandlerTest {

    private fun handle(vararg segments: String) = HomeDeepLinkHandler.handle(DeepLink(segments.toList(), emptyMap()))

    private val home = NavRequest.ResetTo(listOf(HomeNavKey))

    @Test
    fun `no segments opens home`() = assertEquals(home, handle())

    @Test
    fun `home opens home in any case`() {
        assertEquals(home, handle("home"))
        assertEquals(home, handle("HOME"))
    }

    @Test
    fun `other links are not handled`() {
        assertNull(handle("favourite"))
        assertNull(handle("home", "extra"))
        assertNull(handle("pokemon", "25"))
    }
}
