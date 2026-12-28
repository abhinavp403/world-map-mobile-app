package dev.abhinav.worldmap.ui.quiz

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.abhinav.worldmap.domain.QUIZ_LENGTH
import dev.abhinav.worldmap.domain.QuizMode
import dev.abhinav.worldmap.ui.common.ChunkySurface
import dev.abhinav.worldmap.ui.common.EmojiPicture
import dev.abhinav.worldmap.ui.theme.Tone
import dev.abhinav.worldmap.ui.theme.worldColors

private class ModeText(val emoji: String, val name: String, val description: String)

private val QuizMode.text: ModeText
    get() = when (this) {
        QuizMode.CAPITAL ->
            ModeText("🏛️", "Guess the Capital", "We show a country — you pick its capital city")
        QuizMode.COUNTRY ->
            ModeText("🌍", "Guess the Country", "We show a capital — you pick which country it belongs to")
        QuizMode.FLAG ->
            ModeText("🚩", "Guess the Flag", "We show a flag — you name the country")
    }

private val QuizMode.tone: Tone
    @Composable get() = with(MaterialTheme.worldColors) {
        when (this@tone) {
            QuizMode.CAPITAL -> sun
            QuizMode.COUNTRY -> success
            QuizMode.FLAG -> primary
        }
    }

@Composable
fun QuizModeList(bestScores: Map<QuizMode, Int>, onStart: (QuizMode) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            "Ready for a challenge?",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            "$QUIZ_LENGTH questions per round. The options are always neighbours from the same continent, so stay sharp!",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.worldColors.text2,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        QuizMode.entries.forEach { mode ->
            ModeCard(mode.text, mode.tone, best = bestScores[mode], onClick = { onStart(mode) })
        }
    }
}

@Composable
private fun ModeCard(text: ModeText, tone: Tone, best: Int?, onClick: () -> Unit) {
    val colors = MaterialTheme.worldColors
    ChunkySurface(
        onClick = onClick,
        color = tone.soft,
        edge = tone.main,
        contentColor = colors.text1,
        outline = tone.main,
        cornerRadius = 24.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier.size(64.dp).background(tone.main, MaterialTheme.shapes.medium),
                contentAlignment = Alignment.Center,
            ) { EmojiPicture(text.emoji, size = 36.dp) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text.name, style = MaterialTheme.typography.titleLarge)
                Text(text.description, style = MaterialTheme.typography.bodyMedium, color = colors.text2)
                Text(
                    if (best == null) "No best yet" else "🏆 Best: $best/$QUIZ_LENGTH",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .background(colors.card, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }
    }
}
