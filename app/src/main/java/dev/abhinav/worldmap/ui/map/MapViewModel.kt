package dev.abhinav.worldmap.ui.map

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.abhinav.worldmap.data.SettingsRepository
import dev.abhinav.worldmap.data.WorldRepository
import dev.abhinav.worldmap.domain.sortedByName
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MapViewModel(
    private val world: WorldRepository,
    private val settings: SettingsRepository,
    private val random: Random,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState(selectedId = savedState[KEY_SELECTED]))
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val countries = world.countries().sortedByName()
            _uiState.update { it.copy(countries = countries) }
            val map = world.map()
            _uiState.update { it.copy(map = map) }
        }
        viewModelScope.launch {
            settings.settings.collect { saved -> _uiState.update { it.copy(learned = saved.learned) } }
        }
    }

    fun onSelect(countryId: Int?) {
        savedState[KEY_SELECTED] = countryId
        _uiState.update { it.copy(selectedId = countryId) }
    }

    /** Selects a country and moves the map to it. */
    fun onShow(countryId: Int) {
        onSelect(countryId)
        _uiState.update { it.copy(flyToId = countryId) }
    }

    fun onFlownTo() = _uiState.update { it.copy(flyToId = null) }

    /**
     * Shows a country that isn't learned yet, or any at all once they all are. It is one of the
     * largest left, so people start with places they can spot and work down to the islands.
     */
    fun onDiscover() {
        val state = _uiState.value
        val onMap = state.map?.shapes.orEmpty()
            .filter { it.countryId != null && it.countryId != state.selectedId }
            .sortedByDescending { it.frame.width * it.frame.height }
        val candidates = onMap.filter { it.countryId !in state.learnedIds }.ifEmpty { onMap }
        candidates.take(DISCOVER_CHOICE).randomOrNull(random)?.countryId?.let(::onShow)
    }

    fun onToggleLearned(iso2: String) {
        viewModelScope.launch { settings.toggleLearned(iso2) }
    }

    private companion object {
        const val KEY_SELECTED = "selected"
        const val DISCOVER_CHOICE = 25
    }
}
