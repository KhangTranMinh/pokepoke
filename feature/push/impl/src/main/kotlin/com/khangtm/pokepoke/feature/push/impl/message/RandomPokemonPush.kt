package com.khangtm.pokepoke.feature.push.impl.message

import com.khangtm.pokepoke.core.deeplink.DeepLinkConfig

/** A "random Pokémon" push (backend docs/api.md §10.3). [name] is the API name (`mr-mime`); [imageUrl] may be absent. */
internal data class RandomPokemonPush(val pokemonId: Int, val name: String, val imageUrl: String?)

internal object RandomPokemonPushParser {

    const val TYPE_RANDOM_POKEMON = "random_pokemon"

    /** Null for another `type` (future kinds of push must not break this version) or a `pokemonId` that is not a positive integer. */
    fun parse(data: Map<String, String>): RandomPokemonPush? {
        if (data[KEY_TYPE] != TYPE_RANDOM_POKEMON) return null
        val id = data[KEY_POKEMON_ID]?.toIntOrNull()?.takeIf { it > 0 } ?: return null
        return RandomPokemonPush(
            pokemonId = id,
            name = data[KEY_POKEMON_NAME].orEmpty().trim(),
            imageUrl = data[KEY_IMAGE_URL]?.trim()?.takeIf { it.isNotEmpty() },
        )
    }

    private const val KEY_TYPE = "type"
    private const val KEY_POKEMON_ID = "pokemonId"
    private const val KEY_POKEMON_NAME = "pokemonName"
    private const val KEY_IMAGE_URL = "imageUrl"
}

/** `<scheme of the flavor>://pokemon/<id>` (docs/design/deeplinks.md §2); the first scheme of [config] is the app's own. */
internal fun RandomPokemonPush.deepLinkUri(config: DeepLinkConfig): String =
    "${config.schemes.first()}://pokemon/$pokemonId"
