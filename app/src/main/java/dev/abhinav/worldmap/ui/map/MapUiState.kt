package dev.abhinav.worldmap.ui.map

import dev.abhinav.worldmap.domain.Country
import dev.abhinav.worldmap.domain.LearningProgress
import dev.abhinav.worldmap.domain.WorldMap

data class MapUiState(
    val map: WorldMap? = null,
    /** Sorted by name. */
    val countries: List<Country> = emptyList(),
    /** iso2 codes. */
    val learned: Set<String> = emptySet(),
    val selectedId: Int? = null,
    /** A country the map should fly to as soon as it can. */
    val flyToId: Int? = null,
) {
    val countriesById: Map<Int, Country> = countries.associateBy { it.id }
    val learnedIds: Set<Int> = countries.filter { it.iso2 in learned }.mapTo(HashSet()) { it.id }
    val progress = LearningProgress(learnedIds.size, countries.size)
    val selected: Country? get() = countriesById[selectedId]
    val isSelectedOnMap: Boolean = map?.shapes?.any { it.countryId == selectedId } == true
}
