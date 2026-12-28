package dev.abhinav.worldmap.data

import dev.abhinav.worldmap.domain.Country
import dev.abhinav.worldmap.domain.WorldMap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * The bundled country list and map. Both are parsed once, on [dispatcher], and then kept.
 *
 * There is no error result: the files ship inside the APK, so failing to read one is a broken build
 * rather than something a user could recover from.
 */
class WorldRepository(
    private val dispatcher: CoroutineDispatcher,
    private val readAsset: (String) -> String,
) {
    private val countriesLock = Mutex()
    private var cachedCountries: List<Country>? = null

    private val mapLock = Mutex()
    private var cachedMap: WorldMap? = null

    suspend fun countries(): List<Country> = countriesLock.withLock {
        cachedCountries ?: withContext(dispatcher) {
            Json.decodeFromString<List<Country>>(readAsset("countries.json"))
        }.also { cachedCountries = it }
    }

    suspend fun map(): WorldMap = mapLock.withLock {
        cachedMap ?: withContext(dispatcher) {
            Json.decodeFromString<MapFile>(readAsset("map.json")).toWorldMap()
        }.also { cachedMap = it }
    }
}
