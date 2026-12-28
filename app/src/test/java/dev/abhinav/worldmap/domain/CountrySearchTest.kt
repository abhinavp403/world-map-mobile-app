package dev.abhinav.worldmap.domain

import dev.abhinav.worldmap.TestWorld
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CountrySearchTest {

    private fun search(query: String) = TestWorld.countries.search(query).map { it.name }

    @Test
    fun `search ignores accents and case`() {
        assertEquals(listOf("São Tomé and Príncipe"), search("sao"))
        assertEquals(listOf("São Tomé and Príncipe"), search("SÃO TOMÉ"))
        assertEquals(listOf("Moldova"), search("chisinau"))
    }

    @Test
    fun `search matches capitals`() {
        assertEquals(listOf("Kenya"), search("nairobi"))
    }

    @Test
    fun `search accepts a typographic apostrophe`() {
        assertEquals(listOf("Chad"), search("n’djamena"))
    }

    @Test
    fun `blank search keeps everything and nonsense finds nothing`() {
        assertEquals(199, search("  ").size)
        assertTrue(search("zzz").isEmpty())
    }

    @Test
    fun `accented names sort among their unaccented neighbours`() {
        val names = TestWorld.countries.sortedByName().map { it.name }
        val index = names.indexOf("São Tomé and Príncipe")

        assertEquals("San Marino", names[index - 1])
        assertEquals("Saudi Arabia", names[index + 1])
    }
}
