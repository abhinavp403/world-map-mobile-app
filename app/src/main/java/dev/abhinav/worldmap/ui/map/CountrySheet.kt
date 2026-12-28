package dev.abhinav.worldmap.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.abhinav.worldmap.R
import dev.abhinav.worldmap.domain.Country
import dev.abhinav.worldmap.ui.common.ChunkyButton
import dev.abhinav.worldmap.ui.common.EmojiPicture
import dev.abhinav.worldmap.ui.common.QuietButton
import dev.abhinav.worldmap.ui.common.SpeakButton
import dev.abhinav.worldmap.ui.theme.emoji
import dev.abhinav.worldmap.ui.theme.worldColors
import kotlin.math.roundToInt

private val dismissDistance = 72.dp

/** What the map shows about a country. Swipe it down to close it. */
@Composable
fun CountrySheet(
    country: Country,
    learned: Boolean,
    onMap: Boolean,
    shape: Shape,
    onToggleLearned: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.worldColors
    val dismissAt = with(LocalDensity.current) { dismissDistance.toPx() }
    val scroll = rememberScrollState()
    var pulled by remember { mutableFloatStateOf(0f) }

    Surface(
        modifier = modifier
            .offset { IntOffset(0, pulled.roundToInt()) }
            .draggable(
                state = rememberDraggableState { pulled = (pulled + it).coerceAtLeast(0f) },
                orientation = Orientation.Vertical,
                onDragStopped = { if (pulled > dismissAt) onClose() else pulled = 0f },
            ),
        shape = shape,
        color = colors.card,
        shadowElevation = 12.dp,
    ) {
        Column(
            Modifier
                // Only with very large text on a small screen; otherwise a drag closes the sheet.
                .verticalScroll(scroll, enabled = scroll.maxValue > 0)
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 36.dp, height = 4.dp)
                    .background(colors.outline, CircleShape)
            )
            Header(country, onClose)
            Capital(country)
            if (!onMap) {
                Text(
                    "${country.name} is too small to show on this map.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.text2,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LearnedButton(learned, onToggleLearned, Modifier.weight(1f))
                QuietButton("Next country", onNext, Modifier.weight(1f), icon = R.drawable.ic_discover)
            }
        }
    }
}

@Composable
private fun Header(country: Country, onClose: () -> Unit) {
    val colors = MaterialTheme.worldColors
    Row(verticalAlignment = Alignment.CenterVertically) {
        EmojiPicture(country.flag, size = 52.dp)
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    country.name,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .semantics {
                            contentDescription = "${country.name}, ${country.continent.label}. Capital: ${country.capital}"
                            liveRegion = LiveRegionMode.Polite
                        },
                )
                SpeakButton(id = "${country.iso2}-name", text = country.name)
            }
            Text(
                "${country.continent.emoji} ${country.continent.label}",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .background(colors.of(country.continent).soft, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
                    .semantics { contentDescription = country.continent.label },
            )
        }
        IconButton(onClick = onClose, Modifier.align(Alignment.Top)) {
            Icon(painterResource(R.drawable.ic_close), contentDescription = "Close", tint = colors.text2)
        }
    }
}

@Composable
private fun Capital(country: Country) {
    val colors = MaterialTheme.worldColors
    Row(
        Modifier
            .fillMaxWidth()
            .background(colors.sun.soft, MaterialTheme.shapes.medium)
            .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("⭐ Capital city", style = MaterialTheme.typography.labelMedium, color = colors.text2)
            Text(country.capital, style = MaterialTheme.typography.titleLarge)
        }
        SpeakButton(id = "${country.iso2}-capital", text = country.capital)
    }
}

@Composable
private fun LearnedButton(learned: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    ChunkyButton(
        text = if (learned) "Learned!" else "I know it",
        tone = if (learned) MaterialTheme.worldColors.sun else MaterialTheme.worldColors.success,
        onClick = {
            haptics.performHapticFeedback(if (learned) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
            onToggle()
        },
        modifier = modifier.semantics { stateDescription = if (learned) "Learned" else "Not learned yet" },
        icon = R.drawable.ic_check,
    )
}
