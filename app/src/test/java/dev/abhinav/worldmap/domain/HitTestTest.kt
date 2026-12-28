package dev.abhinav.worldmap.domain

import dev.abhinav.worldmap.TestWorld
import dev.abhinav.worldmap.TestWorld.idOf
import org.junit.Assert.assertEquals
import org.junit.Test

class HitTestTest {

    private val map = TestWorld.map

    private fun hitAt(lon: Float, lat: Float, tolerance: Float = 0f): MapHit =
        map.hitTest(WorldMap.projectX(lon), WorldMap.projectY(lat), tolerance)

    private fun country(name: String) = MapHit.CountryHit(idOf(name))

    @Test
    fun `points land in the right country`() {
        assertEquals(country("France"), hitAt(2.35f, 48.86f))
        assertEquals("part of France in the source data", country("French Guiana"), hitAt(-53f, 4f))
        assertEquals("hole in South Africa", country("Lesotho"), hitAt(28.2f, -29.6f))
        assertEquals("split at the date line", country("Russia"), hitAt(-175f, 66.5f))
        assertEquals("split at the date line", country("Fiji"), hitAt(178f, -17.8f))
        assertEquals("Kosovo is grey", MapHit.Untappable, hitAt(20.9f, 42.6f))
        assertEquals(MapHit.Ocean, hitAt(-150f, 0f))
    }

    @Test
    fun `every country on the map is found at its own label`() {
        for (shape in map.shapes) {
            val expected = shape.countryId?.let(MapHit::CountryHit) ?: MapHit.Untappable
            assertEquals(expected, map.hitTest(shape.labelX, shape.labelY, 0f))
        }
    }

    @Test
    fun `every copy of the world answers the same`() {
        val x = WorldMap.projectX(2.35f)
        val y = WorldMap.projectY(48.86f)
        for (turn in -2..2) assertEquals(country("France"), map.hitTest(x + turn * WorldMap.WIDTH, y, 0f))
    }

    @Test
    fun `a near miss picks the nearest country, but only within the tolerance`() {
        // Open water about 130 km south of Jamaica.
        assertEquals(MapHit.Ocean, hitAt(-77.3f, 16.7f))
        assertEquals(country("Jamaica"), hitAt(-77.3f, 16.7f, tolerance = 30f))
        assertEquals(MapHit.Ocean, hitAt(-140f, 35f, tolerance = 30f))
    }

    @Test
    fun `a near miss works across the date line`() {
        // East of Taveuni, on the far side of 180 degrees.
        assertEquals(country("Fiji"), hitAt(-179.3f, -16.9f, tolerance = 15f))
    }
}
