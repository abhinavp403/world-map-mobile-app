package dev.abhinav.worldmap.ui.quiz

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.abhinav.worldmap.R
import dev.abhinav.worldmap.domain.Country
import dev.abhinav.worldmap.domain.QuizMode
import dev.abhinav.worldmap.domain.QuizRound
import dev.abhinav.worldmap.ui.common.ChunkySurface
import dev.abhinav.worldmap.ui.common.EmojiPicture
import dev.abhinav.worldmap.ui.common.LocalSpeaker
import dev.abhinav.worldmap.ui.common.ProgressBar
import dev.abhinav.worldmap.ui.common.QuietButton
import dev.abhinav.worldmap.ui.theme.worldColors

@Composable
fun QuizQuestionPane(round: QuizRound, onAnswer: (iso2: String) -> Unit, onExit: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RoundStatus(round, onExit)
        Question(round, Modifier.padding(top = 20.dp, bottom = 24.dp))
        Options(round, onAnswer)
        // Always takes up room, so that answering doesn't move anything.
        Box(
            Modifier.fillMaxWidth().heightIn(min = 88.dp).padding(top = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (round.isAnswered) Feedback(round)
        }
    }
}

@Composable
private fun RoundStatus(round: QuizRound, onExit: () -> Unit) {
    val colors = MaterialTheme.worldColors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IconButton(onClick = onExit) {
            Icon(painterResource(R.drawable.ic_close), contentDescription = "Exit the quiz")
        }
        ProgressBar(
            fraction = round.index / round.questions.size.toFloat(),
            color = colors.success.main,
            track = colors.outline,
            modifier = Modifier.weight(1f),
            thickness = 14.dp,
        )
        Text(
            "${round.index + 1}/${round.questions.size}",
            style = MaterialTheme.typography.labelLarge,
            color = colors.text2,
            modifier = Modifier.semantics {
                contentDescription = "Question ${round.index + 1} of ${round.questions.size}"
            },
        )
        Text(
            "🔥 ${round.streak}",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier
                .background(colors.sun.soft, CircleShape)
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .semantics { contentDescription = "Streak ${round.streak}" },
        )
    }
}

@Composable
private fun Question(round: QuizRound, modifier: Modifier = Modifier) {
    val country = round.question.country
    val prompt = round.mode.prompt(country)
    Column(
        modifier.semantics(mergeDescendants = true) {
            liveRegion = LiveRegionMode.Polite
            heading()
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        EmojiPicture(round.mode.picture(country), size = if (round.mode == QuizMode.FLAG) 120.dp else 72.dp)
        Text(
            prompt,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            // The prompt for flags never changes, so the number is what makes a screen reader
            // announce the next question.
            modifier = Modifier.semantics {
                contentDescription = "Question ${round.index + 1}. $prompt"
            },
        )
    }
}

@Composable
private fun Options(round: QuizRound, onAnswer: (iso2: String) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 480.dp) 2 else 1
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            round.question.options.chunked(columns).forEach { rowOptions ->
                Row(
                    Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowOptions.forEach { option ->
                        OptionButton(
                            text = round.mode.optionText(option),
                            outcome = outcomeOf(option, round),
                            onClick = { onAnswer(option.iso2) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

private enum class Outcome { UNANSWERED, CORRECT, WRONG_PICK, NOT_PICKED }

private fun outcomeOf(option: Country, round: QuizRound): Outcome = when {
    !round.isAnswered -> Outcome.UNANSWERED
    option.iso2 == round.question.country.iso2 -> Outcome.CORRECT
    option.iso2 == round.picked -> Outcome.WRONG_PICK
    else -> Outcome.NOT_PICKED
}

@Composable
private fun OptionButton(text: String, outcome: Outcome, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.worldColors
    val tone = when (outcome) {
        Outcome.CORRECT -> colors.success
        Outcome.WRONG_PICK -> colors.danger
        else -> null
    }
    val nudge = remember { Animatable(0f) }
    LaunchedEffect(outcome) {
        nudge.snapTo(0f)
        if (outcome == Outcome.CORRECT || outcome == Outcome.WRONG_PICK) {
            nudge.animateTo(1f, keyframes { durationMillis = 350 })
        }
    }
    ChunkySurface(
        onClick = onClick,
        enabled = outcome == Outcome.UNANSWERED,
        color = tone?.soft ?: colors.card,
        edge = tone?.main ?: colors.outline,
        outline = tone?.main ?: colors.outline,
        contentColor = colors.text1,
        modifier = modifier
            .graphicsLayer {
                val wave = kotlin.math.sin(nudge.value * Math.PI).toFloat()
                when (outcome) {
                    Outcome.CORRECT -> {
                        scaleX = 1f + 0.04f * wave
                        scaleY = 1f + 0.04f * wave
                    }
                    Outcome.WRONG_PICK ->
                        translationX = 6.dp.toPx() * wave *
                            kotlin.math.sin(nudge.value * 4 * Math.PI).toFloat()
                    else -> Unit
                }
            }
            .alpha(if (outcome == Outcome.NOT_PICKED) 0.45f else 1f)
            .semantics {
                when (outcome) {
                    Outcome.CORRECT -> stateDescription = "Correct answer"
                    Outcome.WRONG_PICK -> stateDescription = "Your answer, wrong"
                    else -> Unit
                }
            },
    ) {
        Row(
            Modifier.heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            when (outcome) {
                Outcome.CORRECT -> R.drawable.ic_check
                Outcome.WRONG_PICK -> R.drawable.ic_close
                else -> null
            }?.let { mark ->
                Icon(painterResource(mark), contentDescription = null, tint = tone?.main ?: colors.text1, modifier = Modifier.size(24.dp))
            }
            Text(
                text,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

@Composable
private fun Feedback(round: QuizRound) {
    val colors = MaterialTheme.worldColors
    val speaker = LocalSpeaker.current
    val answer = round.question.country
    val answerText = round.mode.optionText(answer)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (round.isCorrect) "✓ Correct!" else "✗ It's $answerText",
            style = MaterialTheme.typography.titleLarge,
            color = if (round.isCorrect) colors.success.main else colors.danger.main,
            modifier = Modifier.semantics {
                contentDescription = if (round.isCorrect) "Correct!" else "Wrong. It's $answerText"
                liveRegion = LiveRegionMode.Assertive
            },
        )
        QuietButton(
            text = "Hear it",
            onClick = { speaker.speak("quiz-${answer.iso2}", answerText) },
            icon = R.drawable.ic_speaker,
        )
    }
}
