package dev.abhinav.worldmap.ui.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.abhinav.worldmap.domain.Country
import dev.abhinav.worldmap.domain.MapShape
import dev.abhinav.worldmap.domain.WorldMap
import dev.abhinav.worldmap.ui.theme.MapColors
import kotlin.math.floor
import kotlin.math.log
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * A flag and name for each country, with a star once it is learned.
 *
 * Which ones fit depends only on the zoom, never on where the map is, so labels don't flicker
 * while it is dragged. Larger countries come first.
 */
class MapLabels(
    map: WorldMap,
    countries: Map<Int, Country>,
    private val measurer: TextMeasurer,
    private val density: Density,
) {
    private class Label(val shape: MapShape, val country: Country)

    private class Text(val flag: TextLayoutResult, val learnedFlag: TextLayoutResult, val name: TextLayoutResult) {
        val height = (flag.size.height + name.size.height).toFloat()
        val width = maxOf(learnedFlag.size.width, name.size.width).toFloat()
    }

    private val labels = map.shapes
        .mapNotNull { shape -> countries[shape.countryId]?.let { Label(shape, it) } }
        .sortedByDescending { it.shape.frame.width * it.shape.frame.height }
    private val texts = HashMap<Int, Text>()

    private var fittedStep = Int.MIN_VALUE
    private var fitted: List<Label> = emptyList()

    fun DrawScope.draw(
        scale: Float,
        toView: (x: Float, y: Float) -> Offset,
        learnedIds: Set<Int>,
        selectedId: Int?,
        colors: MapColors,
    ) {
        fit(scale)
        fitted.forEach { if (it.country.id != selectedId) drawLabel(it, scale, toView, learnedIds, colors) }
        labels.find { it.country.id == selectedId }?.let { drawLabel(it, scale, toView, learnedIds, colors) }
    }

    private fun DrawScope.drawLabel(
        label: Label,
        scale: Float,
        toView: (Float, Float) -> Offset,
        learnedIds: Set<Int>,
        colors: MapColors,
    ) {
        val text = textOf(label.country)
        val at = toView(label.shape.labelX, label.shape.labelY)
        val top = at.y + topOffset(label, text, scale)
        if (at.x + text.width < 0 || at.x - text.width > size.width) return
        if (top + text.height < 0 || top > size.height) return

        val flag = if (label.country.id in learnedIds) text.learnedFlag else text.flag
        val nameAt = Offset(at.x - text.name.size.width / 2f, top + flag.size.height)
        drawText(flag, topLeft = Offset(at.x - flag.size.width / 2f, top))
        drawText(text.name, colors.labelHalo, nameAt, drawStyle = Stroke(3.dp.toPx(), join = StrokeJoin.Round))
        // Without Fill it would keep the halo's outline style.
        drawText(text.name, colors.label, nameAt, drawStyle = Fill)
    }

    /** Centred on the country, or just below it when it is too small to be seen under the label. */
    private fun topOffset(label: Label, text: Text, scale: Float): Float {
        val heightOnScreen = label.shape.frame.height * scale
        return if (heightOnScreen > text.height * 0.8f) -text.height / 2
        else (label.shape.frame.bottom - label.shape.labelY) * scale + with(density) { 2.dp.toPx() }
    }

    private fun fit(scale: Float) {
        val step = floor(log(scale, ZOOM_STEP)).toInt()
        if (step == fittedStep) return
        fittedStep = step
        val stepScale = ZOOM_STEP.pow(step)
        val gap = with(density) { 6.dp.toPx() }
        val smallest = with(density) { 14.dp.toPx() }
        val closeUp = with(density) { CLOSE_UP_SCALE.dp.toPx() }
        val taken = ArrayList<Rect>()
        fitted = labels.filter { label ->
            val frame = label.shape.frame
            val worthShowing = stepScale >= closeUp || maxOf(frame.width, frame.height) * stepScale >= smallest
            if (!worthShowing) return@filter false
            val text = textOf(label.country)
            val rect = Rect(
                Offset(
                    label.shape.labelX * stepScale - text.width / 2 - gap / 2,
                    label.shape.labelY * stepScale + topOffset(label, text, stepScale) - gap / 2,
                ),
                Size(text.width + gap, text.height + gap),
            )
            (taken.none { it.overlaps(rect) }).also { if (it) taken += rect }
        }
    }

    private fun textOf(country: Country) = texts.getOrPut(country.id) {
        val wrap = Constraints(maxWidth = with(density) { (nameStyle.fontSize.toPx() * MAX_NAME_EMS).roundToInt() })
        Text(
            flag = measurer.measure(country.flag, flagStyle),
            learnedFlag = measurer.measure("${country.flag}⭐", flagStyle),
            name = measurer.measure(country.name, nameStyle, constraints = wrap),
        )
    }

    private companion object {
        /** Labels are laid out again each time the zoom changes by this factor. */
        const val ZOOM_STEP = 1.15f

        /** Names wider than this go on two lines. The longest single word is just under it. */
        const val MAX_NAME_EMS = 8

        /** Dp per map unit from which even the smallest countries are named. */
        const val CLOSE_UP_SCALE = 1.4f

        val flagStyle = TextStyle(fontSize = 18.sp, lineHeight = 21.sp)
        val nameStyle = TextStyle(
            fontSize = 13.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}
