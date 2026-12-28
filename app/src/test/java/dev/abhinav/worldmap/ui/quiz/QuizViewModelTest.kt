package dev.abhinav.worldmap.ui.quiz

import androidx.lifecycle.SavedStateHandle
import dev.abhinav.worldmap.MainDispatcherRule
import dev.abhinav.worldmap.TestWorld
import dev.abhinav.worldmap.data.SettingsRepository
import dev.abhinav.worldmap.domain.QuizGenerator
import dev.abhinav.worldmap.domain.QuizMode
import dev.abhinav.worldmap.domain.QuizRound
import dev.abhinav.worldmap.testSettings
import java.io.File
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class QuizViewModelTest {

    @get:Rule val main = MainDispatcherRule()
    @get:Rule val folder = TemporaryFolder()

    private fun TestScope.settings(): SettingsRepository =
        testSettings(File(folder.root, "settings.preferences_pb"), backgroundScope)

    private fun viewModel(settings: SettingsRepository, saved: SavedStateHandle = SavedStateHandle()) =
        QuizViewModel(TestWorld.repository, settings, QuizGenerator(Random(1)), saved)

    private val QuizViewModel.round: QuizRound get() = (uiState.value.stage as QuizStage.Playing).round

    private fun QuizViewModel.answer(correctly: Boolean) {
        val answer = round.question.country
        onAnswer(if (correctly) answer.iso2 else round.question.options.first { it != answer }.iso2)
    }

    private fun after(ms: Long, scope: TestScope) {
        scope.advanceTimeBy(ms)
        scope.runCurrent()
    }

    @Test
    fun `moves on after 1200 ms when right and 2200 ms when wrong`() = runTest(main.dispatcher) {
        val vm = viewModel(settings())
        vm.onStart(QuizMode.CAPITAL)
        runCurrent()

        vm.answer(correctly = true)
        after(1199, this)
        assertEquals(0, vm.round.index)
        after(1, this)
        assertEquals(1, vm.round.index)

        vm.answer(correctly = false)
        after(2199, this)
        assertEquals(1, vm.round.index)
        after(1, this)
        assertEquals(2, vm.round.index)
    }

    @Test
    fun `leaving cancels the timer`() = runTest(main.dispatcher) {
        val vm = viewModel(settings())
        vm.onStart(QuizMode.CAPITAL)
        runCurrent()
        vm.answer(correctly = true)

        vm.onLeave()
        after(5000, this)

        assertEquals(QuizStage.ChooseMode, vm.uiState.value.stage)
    }

    @Test
    fun `a finished round shows the result and saves the best`() = runTest(main.dispatcher) {
        val vm = viewModel(settings())
        vm.onStart(QuizMode.FLAG)
        runCurrent()
        repeat(10) { i ->
            vm.answer(correctly = i != 3)
            after(2200, this)
        }

        val result = (vm.uiState.value.stage as QuizStage.Finished).result
        assertEquals(9, result.score)
        assertEquals(6, result.longestStreak)
        assertTrue(result.isNewBest)
        assertEquals(mapOf(QuizMode.FLAG to 9), vm.uiState.value.bestScores)
    }

    @Test
    fun `a round survives the process being killed mid-question`() = runTest(main.dispatcher) {
        val saved = SavedStateHandle()
        val settings = settings()
        val before = viewModel(settings, saved)
        before.onStart(QuizMode.COUNTRY)
        runCurrent()
        before.answer(correctly = true)
        val answered = before.round

        val after = viewModel(settings, SavedStateHandle(mapOf("stage" to saved.get<String>("stage"))))
        assertEquals(answered, after.round)
        after(1200, this)
        assertEquals(1, after.round.index)
    }
}
