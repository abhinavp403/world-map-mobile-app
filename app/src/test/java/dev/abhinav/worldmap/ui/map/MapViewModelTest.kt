package dev.abhinav.worldmap.ui.map

import androidx.lifecycle.SavedStateHandle
import dev.abhinav.worldmap.MainDispatcherRule
import dev.abhinav.worldmap.TestWorld
import dev.abhinav.worldmap.testSettings
import java.io.File
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModelTest {

    @get:Rule val main = MainDispatcherRule()
    @get:Rule val folder = TemporaryFolder()

    private fun TestScope.viewModel(savedState: SavedStateHandle = SavedStateHandle()): MapViewModel {
        val settings = testSettings(File(folder.root, "settings.preferences_pb"), backgroundScope)
        return MapViewModel(TestWorld.repository, settings, Random(1), savedState).also { runCurrent() }
    }

    @Test
    fun `discover flies to a different, unlearned country every time`() = runTest(main.dispatcher) {
        val vm = viewModel()
        repeat(30) {
            val previous = vm.uiState.value.selectedId
            vm.onDiscover()
            val state = vm.uiState.value
            assertNotEquals(previous, state.selectedId)
            assertEquals(state.selectedId, state.flyToId)
            assertFalse(state.selectedId in state.learnedIds)
            vm.onToggleLearned(state.selected!!.iso2)
            runCurrent()
        }
        assertEquals(30, vm.uiState.value.progress.learned)
    }

    @Test
    fun `a selected country survives the process being killed`() = runTest(main.dispatcher) {
        val saved = SavedStateHandle()
        viewModel(saved).onSelect(TestWorld.idOf("Kenya"))

        val restored = MapViewModel(
            TestWorld.repository, testSettings(File(folder.root, "other.preferences_pb"), backgroundScope), Random(1), saved,
        )
        runCurrent()
        assertEquals("Kenya", restored.uiState.value.selected?.name)
        assertNull("the map keeps its place", restored.uiState.value.flyToId)
    }

    @Test
    fun `a country without a shape can still be shown`() = runTest(main.dispatcher) {
        val vm = viewModel()
        vm.onShow(TestWorld.idOf("Tuvalu"))
        assertNotNull(vm.uiState.value.selected)
        assertFalse(vm.uiState.value.isSelectedOnMap)
        vm.onShow(TestWorld.idOf("Kenya"))
        assertTrue(vm.uiState.value.isSelectedOnMap)
    }
}
