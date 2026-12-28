package dev.abhinav.worldmap.data

import dev.abhinav.worldmap.TestWorld
import dev.abhinav.worldmap.domain.Continent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldRepositoryTest {

    @Test
    fun `bundled countries are complete`() {
        val counts = TestWorld.countries.groupingBy { it.continent }.eachCount()

        assertEquals(199, TestWorld.countries.size)
        assertEquals(199, TestWorld.countries.distinctBy { it.iso2 }.size)
        assertEquals(
            mapOf(
                Continent.AFRICA to 54,
                Continent.ASIA to 49,
                Continent.EUROPE to 44,
                Continent.NORTH_AMERICA to 24,
                Continent.OCEANIA to 14,
                Continent.SOUTH_AMERICA to 14,
            ),
            counts,
        )
    }

    @Test
    fun `every country but Tuvalu has one shape, and the rest are deliberately unnamed`() {
        val ids = TestWorld.map.shapes.mapNotNull { it.countryId }
        val names = TestWorld.countries.associate { it.id to it.name }

        assertEquals(241, TestWorld.map.shapes.size)
        assertEquals(198, ids.size)
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.all { it in names })
        assertEquals(listOf("Tuvalu"), (names - ids.toSet()).values.toList())
    }

    @Test
    fun `flag is built from the iso2 code`() {
        assertEquals("🇫🇷", TestWorld.countries.single { it.iso2 == "FR" }.flag)
    }
}
