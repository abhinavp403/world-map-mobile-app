package dev.abhinav.worldmap.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Decorative: always shown next to the same figure in words. */
@Composable
fun ProgressBar(
    fraction: Float,
    color: Color,
    track: Color,
    modifier: Modifier = Modifier,
    thickness: Dp = 10.dp,
) {
    val shown by animateFloatAsState(fraction, label = "progress")
    Box(
        modifier
            .fillMaxWidth()
            .height(thickness)
            .clip(CircleShape)
            .background(track)
            .drawBehind {
                if (shown == 0f) return@drawBehind
                // Never shorter than a dot, so that the very first step shows.
                val length = (size.width * shown).coerceAtLeast(size.height)
                drawRoundRect(color, size = Size(length, size.height), cornerRadius = CornerRadius(size.height / 2))
            }
    )
}
