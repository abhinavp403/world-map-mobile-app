package dev.abhinav.worldmap.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.abhinav.worldmap.ui.theme.Tone

private val edgeHeight = 4.dp

/** A thick, solid surface that sinks onto its [edge] while it is pressed. */
@Composable
fun ChunkySurface(
    onClick: () -> Unit,
    color: Color,
    edge: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    outline: Color = color,
    cornerRadius: Dp = 18.dp,
    onClickLabel: String? = null,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink by animateDpAsState(if (pressed) edgeHeight else 0.dp, tween(80), label = "press")
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier
            .clickable(interaction, indication = null, enabled, onClickLabel, Role.Button, onClick)
            .padding(top = edgeHeight)
            .background(edge, shape),
        propagateMinConstraints = true,
    ) {
        Box(
            Modifier
                .offset { IntOffset(0, (sink - edgeHeight).roundToPx()) }
                .background(color, shape)
                .border(2.dp, outline, shape),
            propagateMinConstraints = true,
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor, content = content)
        }
    }
}

@Composable
fun ChunkyButton(
    text: String,
    tone: Tone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
) {
    ChunkySurface(onClick, tone.main, tone.edge, tone.onMain, modifier) { ButtonContent(text, icon) }
}

/** For the less important of two choices. */
@Composable
fun QuietButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
) {
    val scheme = MaterialTheme.colorScheme
    ChunkySurface(
        onClick, scheme.surface, scheme.outlineVariant, scheme.onSurface, modifier,
        outline = scheme.outlineVariant,
    ) { ButtonContent(text, icon) }
}

@Composable
private fun ButtonContent(text: String, @DrawableRes icon: Int?) {
    Row(
        Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) Icon(painterResource(icon), contentDescription = null, Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}
