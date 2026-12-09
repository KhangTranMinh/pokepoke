package com.khangtm.pokepoke.business.data.pokemon

import com.khangtm.pokepoke.business.domain.pokemon.EvolutionCondition
import com.khangtm.pokepoke.business.domain.pokemon.EvolutionStage
import com.khangtm.pokepoke.business.domain.pokemon.EvolutionTrigger
import com.khangtm.pokepoke.business.domain.pokemon.PokemonAbility
import com.khangtm.pokepoke.business.domain.pokemon.PokemonFixtures
import com.khangtm.pokepoke.business.domain.pokemon.PokemonStat
import com.khangtm.pokepoke.business.domain.pokemon.PokemonType
import com.khangtm.pokepoke.business.domain.pokemon.StatType
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Mapping of the real backend samples (`src/test/resources/backend_*.json`). */
class PokemonDtoMappersTest {

    private fun summary(id: Int, name: String) = PokemonFixtures.summary(id, name)

    @Test
    fun `list items map to summaries with both image urls and the total is read`() {
        val page = PokemonJsonSamples.list("backend_list.json")
        assertEquals(1351, page.total)
        assertEquals(20, page.items.size)
        assertEquals(
            listOf(summary(1, "bulbasaur"), summary(2, "ivysaur"), summary(3, "venusaur")),
            page.items.take(3).map { it.toSummary() },
        )
        val first = page.items.first().toSummary()
        assertEquals("https://pokepoke-dev.duckdns.org/images/artwork/1.png", first.imageUrl)
        assertEquals("https://pokepoke-dev.duckdns.org/images/thumb/1.png", first.thumbnailUrl)
    }

    @Test
    fun `search items keep the server rank order`() {
        val items = PokemonJsonSamples.search("backend_search_pikahcu.json").items.map { it.toSummary() }
        assertEquals(14, items.size)
        assertEquals(listOf(25, 10083, 10199), items.take(3).map { it.id })
        assertEquals(PokemonFixtures.pikachu, items.first())
    }

    @Test
    fun `bulbasaur detail maps every field`() {
        val detail = PokemonJsonSamples.detail("backend_detail_1.json").toDetail()
        assertEquals(PokemonFixtures.bulbasaur, detail.summary)
        assertEquals(7, detail.heightDecimeters)
        assertEquals(69, detail.weightHectograms)
        assertEquals(64, detail.baseExperience)
        assertEquals(listOf(PokemonType.GRASS, PokemonType.POISON), detail.types)
        assertEquals(listOf(PokemonAbility("overgrow", false), PokemonAbility("chlorophyll", true)), detail.abilities)
        assertEquals(PokemonStat(StatType.HP, 45), detail.stats.first())
        assertEquals(PokemonStat(StatType.SPEED, 45), detail.stats.last())
        assertEquals(6, detail.stats.size)
    }

    @Test
    fun `linear chain keeps conditions on every stage but the root`() {
        val detail = PokemonJsonSamples.detail("backend_detail_1.json").toDetail()
        val expected = EvolutionStage(
            summary(1, "bulbasaur"), null,
            listOf(
                EvolutionStage(
                    summary(2, "ivysaur"), EvolutionCondition(EvolutionTrigger.LEVEL_UP, 16, null),
                    listOf(
                        EvolutionStage(summary(3, "venusaur"), EvolutionCondition(EvolutionTrigger.LEVEL_UP, 32, null), emptyList()),
                    ),
                ),
            ),
        )
        assertEquals(expected, detail.evolutionChain)
    }

    @Test
    fun `pichu pikachu raichu maps a level up without level and a use item`() {
        val detail = PokemonJsonSamples.detail("backend_detail_25.json").toDetail()
        assertEquals(PokemonFixtures.pikachu, detail.summary)
        assertEquals(listOf(PokemonType.ELECTRIC), detail.types)
        assertEquals(summary(172, "pichu"), detail.evolutionChain.pokemon)
        assertNull(detail.evolutionChain.condition)
        val pikachu = detail.evolutionChain.evolvesTo.single()
        assertEquals(EvolutionCondition(EvolutionTrigger.LEVEL_UP, null, null), pikachu.condition)
        assertEquals(EvolutionCondition(EvolutionTrigger.USE_ITEM, null, "thunder-stone"), pikachu.evolvesTo.single().condition)
    }

    @Test
    fun `eevee chain has eight branches and a detail without base experience is nullable`() {
        val detail = PokemonJsonSamples.detail("backend_detail_133.json").toDetail()
        val root = detail.evolutionChain
        assertEquals(summary(133, "eevee"), root.pokemon)
        assertEquals(
            listOf("vaporeon", "jolteon", "flareon", "espeon", "umbreon", "leafeon", "glaceon", "sylveon"),
            root.evolvesTo.map { it.pokemon.name },
        )
        assertEquals(EvolutionCondition(EvolutionTrigger.USE_ITEM, null, "water-stone"), root.evolvesTo[0].condition)
        assertEquals(summary(700, "sylveon"), root.evolvesTo[7].pokemon)
        assertEquals(PokemonFixtures.eeveelutions.map { it.id }, root.evolvesTo.map { it.pokemon.id }.sorted())
    }

    @Test
    fun `unknown keys map to UNKNOWN and OTHER`() {
        val text = PokemonJsonSamples.text("backend_detail_1.json")
            .replace("\"grass\"", "\"shadow\"")
            .replace("\"level-up\"", "\"spin\"")
            .replace("\"name\":\"hp\"", "\"name\":\"accuracy\"")
        val detail = Json { ignoreUnknownKeys = true }.decodeFromString<PokemonDetailDto>(text).toDetail()
        assertEquals(PokemonType.UNKNOWN, detail.types.first())
        assertEquals(StatType.UNKNOWN, detail.stats.first().type)
        assertEquals(EvolutionTrigger.OTHER, detail.evolutionChain.evolvesTo.single().condition?.trigger)
    }

    @Test
    fun `a child stage without a condition has a null condition and a root condition is ignored`() {
        val dto = PokemonJsonSamples.detail("backend_detail_1.json")
        val root = dto.evolutionChain
        val child = root.evolvesTo.single()
        val changed = dto.copy(
            evolutionChain = root.copy(
                condition = child.condition,
                evolvesTo = listOf(child.copy(condition = null)),
            ),
        )
        val chain = changed.toDetail().evolutionChain
        assertNull(chain.condition)
        assertNull(chain.evolvesTo.single().condition)
    }
}
