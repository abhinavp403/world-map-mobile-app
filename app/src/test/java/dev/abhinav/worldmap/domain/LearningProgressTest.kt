package dev.abhinav.worldmap.domain

import dev.abhinav.worldmap.TestWorld
import org.junit.Assert.assertEquals
import org.junit.Test

class LearningProgressTest {

    private fun progress(learned: Int) = LearningProgress(learned, total = 199)

    @Test
    fun `rank rises with the number learned`() {
        assertEquals(Rank.NEWCOMER, progress(4).rank)
        assertEquals(Rank.TRAVELLER, progress(5).rank)
        assertEquals(Rank.EXPLORER, progress(49).rank)
        assertEquals(Rank.WORLD_MASTER, progress(199).rank)
    }

    @Test
    fun `the top rank needs every country`() {
        assertEquals(TestWorld.countries.size, Rank.entries.last().from)
    }

    @Test
    fun `encouragement points at the next rank`() {
        assertEquals("Learn your first country today!", progress(0).encouragement)
        assertEquals("2 more to become a Traveller", progress(3).encouragement)
        assertEquals("1 more to become an Explorer", progress(19).encouragement)
        assertEquals("You know every country in the world!", progress(199).encouragement)
    }
}
