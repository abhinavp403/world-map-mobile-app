package dev.abhinav.worldmap.ui.countries

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.abhinav.worldmap.data.SettingsRepository
import dev.abhinav.worldmap.data.WorldRepository
import dev.abhinav.worldmap.domain.Continent
import dev.abhinav.worldmap.domain.search
import dev.abhinav.worldmap.domain.sortedByName
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CountriesViewModel(
    private val world: WorldRepository,
    private val settings: SettingsRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CountriesUiState(
            query = savedState[KEY_QUERY] ?: "",
            expanded = savedState.get<Array<String>>(KEY_EXPANDED).orEmpty()
                .map(Continent::valueOf).toSet(),
        )
    )
    val uiState: StateFlow<CountriesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val countries = world.countries().sortedByName()
            _uiState.update { it.copy(countries = countries) }
        }
        viewModelScope.launch {
            settings.settings.collect { saved -> _uiState.update { it.copy(learned = saved.learned) } }
        }
    }

    /** Opens the continents that have matches. Clearing the search closes everything again. */
    fun onQueryChange(query: String) {
        savedState[KEY_QUERY] = query
        val expanded = if (query.isBlank()) emptySet()
        else _uiState.value.countries.orEmpty().search(query).map { it.continent }.toSet()
        _uiState.update { it.copy(query = query) }
        setExpanded(expanded)
    }

    fun onToggleContinent(continent: Continent) {
        val expanded = _uiState.value.expanded
        setExpanded(if (continent in expanded) expanded - continent else expanded + continent)
    }

    fun onExpandAll() = setExpanded(Continent.entries.toSet())

    fun onCollapseAll() = setExpanded(emptySet())

    fun onToggleLearned(iso2: String) {
        viewModelScope.launch { settings.toggleLearned(iso2) }
    }

    private fun setExpanded(expanded: Set<Continent>) {
        savedState[KEY_EXPANDED] = expanded.map { it.name }.toTypedArray()
        _uiState.update { it.copy(expanded = expanded) }
    }

    private companion object {
        const val KEY_QUERY = "query"
        const val KEY_EXPANDED = "expanded"
    }
}
