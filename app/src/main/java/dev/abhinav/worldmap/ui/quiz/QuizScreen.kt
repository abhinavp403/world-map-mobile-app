package dev.abhinav.worldmap.ui.quiz

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.abhinav.worldmap.ui.common.Confetti
import dev.abhinav.worldmap.ui.theme.worldColors
import org.koin.androidx.compose.koinViewModel

private const val CELEBRATION_SCORE = 6

@Composable
fun QuizScreen(viewModel: QuizViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val stage = state.stage

    BackHandler(enabled = stage != QuizStage.ChooseMode, onBack = viewModel::onLeave)

    Box(
        Modifier.fillMaxSize().background(MaterialTheme.worldColors.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Each stage starts scrolled to the top.
        key(stage::class) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                when (stage) {
                    QuizStage.ChooseMode -> QuizModeList(state.bestScores, onStart = viewModel::onStart)
                    is QuizStage.Playing -> QuizQuestionPane(
                        round = stage.round,
                        onAnswer = viewModel::onAnswer,
                        onExit = viewModel::onLeave,
                    )
                    is QuizStage.Finished -> QuizResultPane(
                        result = stage.result,
                        onPlayAgain = { viewModel.onStart(stage.result.mode) },
                        onChangeMode = viewModel::onLeave,
                    )
                }
            }
        }
        if (stage is QuizStage.Finished && stage.result.score >= CELEBRATION_SCORE) {
            Confetti(Modifier.matchParentSize())
        }
    }
}
