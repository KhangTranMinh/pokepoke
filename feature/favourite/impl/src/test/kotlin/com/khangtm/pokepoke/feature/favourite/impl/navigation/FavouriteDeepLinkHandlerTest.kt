package com.khangtm.pokepoke.feature.favourite.impl.navigation

import com.khangtm.pokepoke.core.deeplink.DeepLink
import com.khangtm.pokepoke.core.navigation.NavRequest
import com.khangtm.pokepoke.feature.favourite.api.FavouriteNavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FavouriteDeepLinkHandlerTest {

    private fun handle(vararg segments: String) =
        FavouriteDeepLinkHandler.handle(DeepLink(segments.toList(), emptyMap()))

    @Test
    fun `favourite opens the favourites tab in any case`() {
        val expected = NavRequest.ResetTo(listOf(FavouriteNavKey))

        assertEquals(expected, handle("favourite"))
        assertEquals(expected, handle("FAVOURITE"))
    }

    @Test
    fun `other links are not handled`() {
        assertNull(handle())
        assertNull(handle("home"))
        assertNull(handle("favourite", "extra"))
    }
}
