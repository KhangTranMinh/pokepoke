package com.khangtm.pokepoke.feature.details.impl.navigation

import com.khangtm.pokepoke.core.deeplink.DeepLink
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.feature.details.api.DetailsNavKey
import com.khangtm.pokepoke.feature.home.api.HomeNavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DetailsDeepLinkHandlerTest {

    private fun handle(vararg segments: String) =
        DetailsDeepLinkHandler.handle(DeepLink(segments.toList(), emptyMap()))

    @Test
    fun `a valid id opens the details above home`() {
        assertEquals(NavRequest.ResetTo(listOf(HomeNavKey, DetailsNavKey(25))), handle("pokemon", "25"))
        assertEquals(NavRequest.ResetTo(listOf(HomeNavKey, DetailsNavKey(1))), handle("POKEMON", "1"))
    }

    @Test
    fun `an id that is not a positive integer is not handled`() {
        assertNull(handle("pokemon", "0"))
        assertNull(handle("pokemon", "-5"))
        assertNull(handle("pokemon", "abc"))
        assertNull(handle("pokemon", "2.5"))
        assertNull(handle("pokemon", "99999999999"))
    }

    @Test
    fun `other links are not handled`() {
        assertNull(handle())
        assertNull(handle("pokemon"))
        assertNull(handle("pokemon", "25", "extra"))
        assertNull(handle("move", "25"))
    }
}
