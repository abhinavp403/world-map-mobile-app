package dev.abhinav.worldmap.ui.quiz

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.abhinav.worldmap.data.SettingsRepository
import dev.abhinav.worldmap.data.WorldRepository
import dev.abhinav.worldmap.domain.QuizGenerator
import dev.abhinav.worldmap.domain.QuizMode
import dev.abhinav.worldmap.domain.QuizResult
import dev.abhinav.worldmap.domain.QuizRound
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
sealed interface QuizStage {
    @Serializable
    data object ChooseMode : QuizStage

    @Serializable
    data class Playing(val round: QuizRound) : QuizStage

    @Serializable
    data class Finished(val result: QuizResult) : QuizStage
}

data class QuizUiState(
    val stage: QuizStage = QuizStage.ChooseMode,
    val bestScores: Map<QuizMode, Int> = emptyMap(),
)

class QuizViewModel(
    private val world: WorldRepository,
    private val settings: SettingsRepository,
    private val generator: QuizGenerator,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        QuizUiState(
            stage = savedState.get<String>(KEY_STAGE)
                ?.let { Json.decodeFromString<QuizStage>(it) }
                ?: QuizStage.ChooseMode,
        )
    )
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    /** Moves on from an answered question. Lives here so that rotating the phone can't restart it. */
    private var advanceJob: Job? = null

    init {
        viewModelScope.launch {
            settings.settings.collect { saved ->
                _uiState.update { it.copy(bestScores = saved.bestScores) }
            }
        }
        currentRound()?.let { if (it.isAnswered) scheduleAdvance(it) }
    }

    fun onStart(mode: QuizMode) {
        advanceJob?.cancel()
        viewModelScope.launch {
            setStage(QuizStage.Playing(generator.newRound(mode, world.countries())))
        }
    }

    fun onAnswer(iso2: String) {
        val round = currentRound() ?: return
        if (round.isAnswered) return
        val answered = round.answer(iso2)
        setStage(QuizStage.Playing(answered))
        scheduleAdvance(answered)
    }

    fun onLeave() {
        advanceJob?.cancel()
        setStage(QuizStage.ChooseMode)
    }

    private fun scheduleAdvance(round: QuizRound) {
        advanceJob = viewModelScope.launch {
            delay(if (round.isCorrect) DELAY_CORRECT_MS else DELAY_WRONG_MS)
            setStage(
                if (round.isLastQuestion) QuizStage.Finished(finish(round))
                else QuizStage.Playing(round.next())
            )
        }
    }

    private suspend fun finish(round: QuizRound) = QuizResult(
        mode = round.mode,
        score = round.score,
        longestStreak = round.longestStreak,
        previousBest = settings.recordScore(round.mode, round.score),
    )

    private fun currentRound(): QuizRound? = (_uiState.value.stage as? QuizStage.Playing)?.round

    private fun setStage(stage: QuizStage) {
        savedState[KEY_STAGE] = Json.encodeToString<QuizStage>(stage)
        _uiState.update { it.copy(stage = stage) }
    }

    private companion object {
        const val KEY_STAGE = "stage"
        const val DELAY_CORRECT_MS = 1200L
        const val DELAY_WRONG_MS = 2200L
    }
}
