package dev.abhinav.worldmap.ui.common

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.abhinav.worldmap.R
import dev.abhinav.worldmap.data.Speaker
import dev.abhinav.worldmap.ui.theme.worldColors

val LocalSpeaker = staticCompositionLocalOf<Speaker> { error("No Speaker provided") }

/** [id] tells apart buttons that say the same word, such as Singapore the country and the capital. */
@Composable
fun SpeakButton(id: String, text: String, modifier: Modifier = Modifier) {
    val speaker = LocalSpeaker.current
    val speakingId by speaker.speakingId.collectAsStateWithLifecycle()
    val colors = MaterialTheme.worldColors
    val speaking = speakingId == id

    IconButton(
        onClick = { speaker.speak(id, text) },
        modifier = modifier.size(48.dp),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = if (speaking) colors.primary.soft else colors.primary.soft.copy(alpha = 0f),
            contentColor = if (speaking) colors.primary.main else colors.text2,
        ),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_speaker),
            contentDescription = "Pronounce $text",
            modifier = Modifier.size(22.dp),
        )
    }
}
