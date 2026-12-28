package dev.abhinav.worldmap.ui.countries

import androidx.lifecycle.SavedStateHandle
import dev.abhinav.worldmap.MainDispatcherRule
import dev.abhinav.worldmap.TestWorld
import dev.abhinav.worldmap.domain.Continent
import dev.abhinav.worldmap.testSettings
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class CountriesViewModelTest {

    @get:Rule val main = MainDispatcherRule()
    @get:Rule val folder = TemporaryFolder()

    private fun TestScope.viewModel(): CountriesViewModel {
        val settings = testSettings(File(folder.root, "settings.preferences_pb"), backgroundScope)
        return CountriesViewModel(TestWorld.repository, settings, SavedStateHandle()).also { runCurrent() }
    }

    @Test
    fun `starts collapsed, in continent order`() = runTest(main.dispatcher) {
        val state = viewModel().uiState.value

        assertEquals(
            listOf("Africa", "Asia", "Europe", "North America", "Oceania", "South America"),
            state.sections.map { it.continent.label },
        )
        assertTrue(state.sections.none { it.expanded })
        assertEquals(199, state.matchCount)
    }

    @Test
    fun `searching opens matching sections and clearing closes them`() = runTest(main.dispatcher) {
        val vm = viewModel()

        vm.onQueryChange("sao")
        val found = vm.uiState.value
        assertEquals(1, found.matchCount)
        assertEquals(setOf(Continent.AFRICA), found.expanded)
        assertEquals("the header still counts the whole continent", 54, found.sections.single().total)

        vm.onQueryChange("")
        assertEquals(199, vm.uiState.value.matchCount)
        assertTrue(vm.uiState.value.expanded.isEmpty())
    }

    @Test
    fun `marking a country learned counts towards its continent`() = runTest(main.dispatcher) {
        val vm = viewModel()
        vm.onToggleLearned("KE")
        runCurrent()

        assertEquals(1, vm.uiState.value.sections.first { it.continent == Continent.AFRICA }.learned)
    }
}
