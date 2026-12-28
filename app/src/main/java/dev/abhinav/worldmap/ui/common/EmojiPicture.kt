package dev.abhinav.worldmap.ui.common

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp

/**
 * A flag or other emoji shown as a picture: it keeps its size when the user enlarges text, and is
 * silent in a screen reader because the name is always beside it.
 */
@Composable
fun EmojiPicture(emoji: String, size: Dp, modifier: Modifier = Modifier) {
    val fontSize = with(LocalDensity.current) { size.toSp() }
    Text(
        text = emoji,
        fontSize = fontSize,
        lineHeight = fontSize * 1.2f,
        maxLines = 1,
        softWrap = false,
        modifier = modifier.clearAndSetSemantics {},
    )
}
