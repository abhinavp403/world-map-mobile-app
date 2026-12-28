package dev.abhinav.worldmap.ui.quiz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.abhinav.worldmap.domain.QUIZ_LENGTH
import dev.abhinav.worldmap.domain.QuizResult
import dev.abhinav.worldmap.ui.common.ChunkyButton
import dev.abhinav.worldmap.ui.common.EmojiPicture
import dev.abhinav.worldmap.ui.common.QuietButton
import dev.abhinav.worldmap.ui.theme.worldColors

@Composable
fun QuizResultPane(result: QuizResult, onPlayAgain: () -> Unit, onChangeMode: () -> Unit) {
    val colors = MaterialTheme.worldColors
    Column(
        Modifier.fillMaxWidth().padding(top = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        EmojiPicture(result.tier.emoji, size = 104.dp)
        Text(
            "${result.score}/$QUIZ_LENGTH",
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier.semantics {
                contentDescription = "Round finished. You scored ${result.score} out of $QUIZ_LENGTH"
                liveRegion = LiveRegionMode.Polite
            },
        )
        Text(
            result.tier.message,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            "Longest streak: ${result.longestStreak}",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.text2,
        )
        Text(
            if (result.isNewBest) "🎉 New personal best!"
            else "Personal best: ${result.previousBest}/$QUIZ_LENGTH",
            style = MaterialTheme.typography.titleMedium,
        )
        FlowRow(
            Modifier.padding(top = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ChunkyButton("Play again", colors.success, onPlayAgain)
            QuietButton("Change mode", onChangeMode)
        }
    }
}
