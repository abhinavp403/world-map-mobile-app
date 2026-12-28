package dev.abhinav.worldmap

import dev.abhinav.worldmap.data.WorldRepository
import dev.abhinav.worldmap.domain.Country
import dev.abhinav.worldmap.domain.WorldMap
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/** The assets that ship in the app, read straight from the source tree. */
object TestWorld {
    val repository = WorldRepository(Dispatchers.Unconfined) { File("src/main/assets", it).readText() }
    val countries: List<Country> by lazy { runBlocking { repository.countries() } }
    val map: WorldMap by lazy { runBlocking { repository.map() } }

    fun idOf(name: String): Int = countries.single { it.name == name }.id
}
