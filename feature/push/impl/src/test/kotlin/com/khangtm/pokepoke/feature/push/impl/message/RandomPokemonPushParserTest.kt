package com.khangtm.pokepoke.feature.push.impl.message

import com.khangtm.pokepoke.core.deeplink.DeepLinkConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RandomPokemonPushParserTest {

    private val full = mapOf(
        "type" to "random_pokemon",
        "pokemonId" to "25",
        "pokemonName" to "pikachu",
        "imageUrl" to "https://pokepoke-prod.duckdns.org/images/thumb/25.png",
        "slotAt" to "2026-12-10T06:00:00Z",
    )

    @Test
    fun `a full payload is parsed`() {
        assertEquals(
            RandomPokemonPush(25, "pikachu", "https://pokepoke-prod.duckdns.org/images/thumb/25.png"),
            RandomPokemonPushParser.parse(full),
        )
    }

    @Test
    fun `name and image are optional`() {
        val push = RandomPokemonPushParser.parse(mapOf("type" to "random_pokemon", "pokemonId" to "7", "imageUrl" to " "))

        assertEquals(RandomPokemonPush(7, "", null), push)
    }

    @Test
    fun `another type is ignored`() {
        assertNull(RandomPokemonPushParser.parse(full + ("type" to "news")))
        assertNull(RandomPokemonPushParser.parse(full - "type"))
    }

    @Test
    fun `an id that is not a positive integer is ignored`() {
        listOf("0", "-3", "abc", "", "2.5", "99999999999").forEach { id ->
            assertNull("id '$id'", RandomPokemonPushParser.parse(full + ("pokemonId" to id)))
        }
        assertNull(RandomPokemonPushParser.parse(full - "pokemonId"))
    }

    @Test
    fun `the link uses the scheme of the flavor`() {
        val push = RandomPokemonPush(25, "pikachu", null)

        assertEquals("pokepoke-dev://pokemon/25", push.deepLinkUri(DeepLinkConfig(setOf("pokepoke-dev"), setOf("dev.pokepoke.com"))))
        assertEquals("pokepoke-qa://pokemon/25", push.deepLinkUri(DeepLinkConfig(setOf("pokepoke-qa"), setOf("qa.pokepoke.com"))))
        assertEquals("pokepoke-stg://pokemon/25", push.deepLinkUri(DeepLinkConfig(setOf("pokepoke-stg"), setOf("stg.pokepoke.com"))))
        assertEquals("pokepoke://pokemon/25", push.deepLinkUri(DeepLinkConfig(setOf("pokepoke"), setOf("pokepoke.com"))))
    }
}
