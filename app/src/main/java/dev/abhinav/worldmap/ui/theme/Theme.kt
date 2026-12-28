package dev.abhinav.worldmap.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Dynamic colour is deliberately not offered: continent and map colours carry meaning. */
@Composable
fun WorldMapTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkWorldColors else LightWorldColors
    val scheme = remember(darkTheme) { colors.toColorScheme(darkTheme) }
    CompositionLocalProvider(LocalWorldColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = typography, shapes = shapes, content = content)
    }
}

val MaterialTheme.worldColors: WorldColors
    @Composable @ReadOnlyComposable
    get() = LocalWorldColors.current

/** A step larger and bolder than Material's defaults, for names people are trying to remember. */
private val typography = Typography().run {
    copy(
        displaySmall = displaySmall.heavy(),
        headlineMedium = headlineMedium.heavy(),
        headlineSmall = headlineSmall.heavy(),
        titleLarge = titleLarge.heavy(),
        titleMedium = titleMedium.copy(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        titleSmall = titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
        bodyLarge = bodyLarge.copy(fontSize = 17.sp, letterSpacing = 0.sp),
        bodyMedium = bodyMedium.copy(fontSize = 15.sp, lineHeight = 21.sp, letterSpacing = 0.sp),
        labelLarge = labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
        labelMedium = labelMedium.copy(fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp),
    )
}

private fun TextStyle.heavy() = copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.sp)

private val shapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private fun WorldColors.toColorScheme(dark: Boolean) =
    (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = primary.main,
        onPrimary = primary.onMain,
        primaryContainer = primary.soft,
        onPrimaryContainer = text1,
        secondary = primary.main,
        onSecondary = primary.onMain,
        secondaryContainer = primary.soft,
        onSecondaryContainer = text1,
        background = background,
        onBackground = text1,
        surface = card,
        surfaceTint = card,
        onSurface = text1,
        surfaceVariant = background,
        onSurfaceVariant = text2,
        surfaceContainerLowest = card,
        surfaceContainerLow = card,
        surfaceContainer = card,
        surfaceContainerHigh = card,
        surfaceContainerHighest = card,
        outline = text2,
        outlineVariant = outline,
        error = danger.main,
        onError = danger.onMain,
    )
