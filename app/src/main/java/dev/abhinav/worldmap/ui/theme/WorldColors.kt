package dev.abhinav.worldmap.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import dev.abhinav.worldmap.domain.Continent

/** A colour for something solid, the darker edge beneath it, and a pale version for backgrounds. */
@Immutable
data class Tone(val main: Color, val edge: Color, val soft: Color, val onMain: Color)

@Immutable
data class WorldColors(
    val background: Color,
    val card: Color,
    val outline: Color,
    val text1: Color,
    val text2: Color,
    val primary: Tone,
    val success: Tone,
    val danger: Tone,
    val sun: Tone,
    val africa: Tone,
    val asia: Tone,
    val europe: Tone,
    val northAmerica: Tone,
    val oceania: Tone,
    val southAmerica: Tone,
    val map: MapColors,
) {
    fun of(continent: Continent): Tone = when (continent) {
        Continent.AFRICA -> africa
        Continent.ASIA -> asia
        Continent.EUROPE -> europe
        Continent.NORTH_AMERICA -> northAmerica
        Continent.OCEANIA -> oceania
        Continent.SOUTH_AMERICA -> southAmerica
    }
}

@Immutable
data class MapColors(
    val ocean: Color,
    /** Six colours, so that neighbours never match. Each turns vivid once the country is learned. */
    val land: List<Color>,
    val learnedLand: List<Color>,
    val unnamedLand: Color,
    val ice: Color,
    val border: Color,
    val label: Color,
    val labelHalo: Color,
    val selection: Color,
)

val LightWorldColors = WorldColors(
    background = Color(0xFFF1F7FE),
    card = Color(0xFFFFFFFF),
    outline = Color(0xFFD5E1EF),
    text1 = Color(0xFF14213D),
    text2 = Color(0xFF4C5B76),
    primary = Tone(Color(0xFF1767DB), Color(0xFF0F4CA6), Color(0xFFDDEBFF), Color.White),
    success = Tone(Color(0xFF16803F), Color(0xFF0E5F2D), Color(0xFFDCF6E4), Color.White),
    danger = Tone(Color(0xFFCF3030), Color(0xFF9D1F1F), Color(0xFFFFE3E1), Color.White),
    sun = Tone(Color(0xFFFFC533), Color(0xFFD99A00), Color(0xFFFFF3CF), Color(0xFF3D2B00)),
    africa = Tone(Color(0xFFE77F24), Color(0xFFB85D0E), Color(0xFFFFEBD6), Color.White),
    asia = Tone(Color(0xFFE2504A), Color(0xFFB03530), Color(0xFFFFE4E1), Color.White),
    europe = Tone(Color(0xFF3B7DE0), Color(0xFF2459AB), Color(0xFFE0ECFF), Color.White),
    northAmerica = Tone(Color(0xFF2F9E58), Color(0xFF1D723D), Color(0xFFDDF5E5), Color.White),
    oceania = Tone(Color(0xFF1296A6), Color(0xFF0A6A76), Color(0xFFD7F3F6), Color.White),
    southAmerica = Tone(Color(0xFF8A5BD6), Color(0xFF653CA8), Color(0xFFEEE5FF), Color.White),
    map = MapColors(
        ocean = Color(0xFFC4E8FA),
        land = listOf(
            Color(0xFFD9EFBF), Color(0xFFFBD9BD), Color(0xFFE2D8FB),
            Color(0xFFFBF0BE), Color(0xFFCDD7FA), Color(0xFFFAD3DC),
        ),
        learnedLand = listOf(
            Color(0xFF8FD14F), Color(0xFFFF9F52), Color(0xFFB08CF5),
            Color(0xFFFFD43B), Color(0xFF7C9BF7), Color(0xFFFF8BA7),
        ),
        unnamedLand = Color(0xFFDDE3EA),
        ice = Color(0xFFF7FBFF),
        border = Color(0xFF6B7A92),
        label = Color(0xFF14213D),
        labelHalo = Color(0xF2FFFFFF),
        selection = Color(0xFFE02D3C),
    ),
)

val DarkWorldColors = WorldColors(
    background = Color(0xFF0F1828),
    card = Color(0xFF1B273B),
    outline = Color(0xFF33425C),
    text1 = Color(0xFFF2F6FD),
    text2 = Color(0xFFB2BFD4),
    primary = Tone(Color(0xFF7DB2FF), Color(0xFF4A7FCC), Color(0xFF22395E), Color(0xFF07203F)),
    success = Tone(Color(0xFF5FD68A), Color(0xFF35A05D), Color(0xFF1B4030), Color(0xFF04280F)),
    danger = Tone(Color(0xFFFF8A80), Color(0xFFC75A52), Color(0xFF4B2730), Color(0xFF3B0605)),
    sun = Tone(Color(0xFFFFCF55), Color(0xFFC9972A), Color(0xFF453A20), Color(0xFF3D2B00)),
    africa = Tone(Color(0xFFFFAA5C), Color(0xFFC27632), Color(0xFF45321F), Color(0xFF3A1D00)),
    asia = Tone(Color(0xFFFF8A80), Color(0xFFC75A52), Color(0xFF482A31), Color(0xFF3B0605)),
    europe = Tone(Color(0xFF86B4FF), Color(0xFF5580C4), Color(0xFF24385A), Color(0xFF07203F)),
    northAmerica = Tone(Color(0xFF6BD694), Color(0xFF3F9E64), Color(0xFF1D4031), Color(0xFF04280F)),
    oceania = Tone(Color(0xFF5DD3E0), Color(0xFF3498A3), Color(0xFF17404A), Color(0xFF00282E)),
    southAmerica = Tone(Color(0xFFC3A2FF), Color(0xFF8C6BC9), Color(0xFF372F56), Color(0xFF230A4D)),
    map = MapColors(
        ocean = Color(0xFF12243C),
        land = listOf(
            Color(0xFF46583D), Color(0xFF64503F), Color(0xFF514A6B),
            Color(0xFF625A3A), Color(0xFF435072), Color(0xFF654554),
        ),
        learnedLand = listOf(
            Color(0xFF6FAE3C), Color(0xFFD97F38), Color(0xFF8D6BD6),
            Color(0xFFCFA62A), Color(0xFF5C7EDD), Color(0xFFD9647F),
        ),
        unnamedLand = Color(0xFF38455A),
        ice = Color(0xFF8593A8),
        border = Color(0xFF0C1727),
        label = Color(0xFFF7FAFF),
        labelHalo = Color(0xE60C1727),
        selection = Color(0xFFFFE066),
    ),
)

val Continent.emoji: String
    get() = when (this) {
        Continent.AFRICA -> "🦁"
        Continent.ASIA -> "🐼"
        Continent.EUROPE -> "🏰"
        Continent.NORTH_AMERICA -> "🗽"
        Continent.OCEANIA -> "🦘"
        Continent.SOUTH_AMERICA -> "🦙"
    }

val LocalWorldColors = staticCompositionLocalOf { LightWorldColors }
