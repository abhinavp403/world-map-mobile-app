package dev.abhinav.worldmap.ui.countries

import dev.abhinav.worldmap.domain.Continent
import dev.abhinav.worldmap.domain.Country
import dev.abhinav.worldmap.domain.LearningProgress
import dev.abhinav.worldmap.domain.search

data class CountriesUiState(
    /** Sorted by name; null while loading. */
    val countries: List<Country>? = null,
    val learned: Set<String> = emptySet(),
    val query: String = "",
    val expanded: Set<Continent> = emptySet(),
) {
    val sections: List<ContinentSection> = countries?.let { all ->
        val matches = all.search(query).groupBy { it.continent }
        val totals = all.groupBy { it.continent }
        Continent.entries.mapNotNull { continent ->
            val shown = matches[continent] ?: return@mapNotNull null
            val everyone = totals.getValue(continent)
            ContinentSection(
                continent = continent,
                countries = shown,
                total = everyone.size,
                learned = everyone.count { it.iso2 in learned },
                expanded = continent in expanded,
            )
        }
    }.orEmpty()

    val progress = LearningProgress(
        learned = countries.orEmpty().count { it.iso2 in learned },
        total = countries.orEmpty().size,
    )

    val matchCount: Int = sections.sumOf { it.countries.size }
}

data class ContinentSection(
    val continent: Continent,
    /** Those that match the search. */
    val countries: List<Country>,
    /** Size of the whole continent, whatever the search. */
    val total: Int,
    val learned: Int,
    val expanded: Boolean,
)
