package dev.abhinav.worldmap.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import dev.abhinav.worldmap.ui.theme.worldColors
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private const val PIECES = 70
private const val FALL_MS = 2600

private class Piece(random: Random) {
    val x = random.nextFloat()
    val delay = random.nextFloat() * 0.35f
    val sway = random.nextFloat()
    val spin = random.nextFloat() * 900 - 450
    val color = random.nextInt(6)
}

/** One shower of paper. Skipped when the user has animations turned off. */
@Composable
fun Confetti(modifier: Modifier = Modifier) {
    val pieces = remember { List(PIECES) { Piece(Random) } }
    val fall = remember { Animatable(0f) }
    val colors = MaterialTheme.worldColors.map.learnedLand
    LaunchedEffect(Unit) { fall.animateTo(1f, tween(FALL_MS, easing = LinearEasing)) }

    Canvas(modifier) {
        val paper = Size(7.dp.toPx(), 12.dp.toPx())
        for (piece in pieces) {
            val progress = (fall.value - piece.delay) / (1 - 0.35f)
            if (progress <= 0f || progress >= 1f) continue
            val sway = sin((progress * 2 + piece.sway) * 2 * PI).toFloat() * 16.dp.toPx()
            val at = Offset(piece.x * size.width + sway, progress * (size.height + paper.height) - paper.height)
            rotate(piece.spin * progress, pivot = at) {
                drawRect(colors[piece.color], at, paper, alpha = (4 * (1 - progress)).coerceAtMost(1f))
            }
        }
    }
}
