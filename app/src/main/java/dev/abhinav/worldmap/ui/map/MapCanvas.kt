package dev.abhinav.worldmap.ui.map

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import dev.abhinav.worldmap.domain.Country
import dev.abhinav.worldmap.domain.MapHit
import dev.abhinav.worldmap.domain.MapRect
import dev.abhinav.worldmap.domain.MapShape
import dev.abhinav.worldmap.domain.MapViewport
import dev.abhinav.worldmap.domain.Outline
import dev.abhinav.worldmap.domain.WorldMap
import dev.abhinav.worldmap.domain.hitTest
import dev.abhinav.worldmap.ui.theme.MapColors

private const val DOUBLE_TAP_ZOOM = 2f
private val tapTolerance = 24.dp
private val borderWidth = 0.6.dp
private val selectionWidth = 2.5.dp

@Composable
fun MapCanvas(
    map: WorldMap,
    countries: Map<Int, Country>,
    learnedIds: Set<Int>,
    selectedId: Int?,
    viewport: MapViewport,
    cameraState: MapCameraState,
    colors: MapColors,
    onHit: (hit: MapHit, at: Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Paths are in map units and built once: zoom, pan and theme only change how they are drawn.
    val shapes = remember(map) { map.shapes.map(::ShapePaths) }
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val labels = remember(map, countries, density) { MapLabels(map, countries, measurer, density) }

    val currentViewport by rememberUpdatedState(viewport)
    val currentOnHit by rememberUpdatedState(onHit)

    Canvas(
        modifier
            .clipToBounds()
            .pointerInput(map, cameraState) {
                detectMapGestures(object : MapGestureListener {
                    override fun onTouch() = cameraState.stop()

                    override fun onTap(position: Offset) {
                        val camera = cameraState.camera
                        val hit = map.hitTest(
                            x = currentViewport.toMapX(camera, position.x),
                            y = currentViewport.toMapY(camera, position.y),
                            tolerance = tapTolerance.toPx() / currentViewport.scale(camera.zoom),
                        )
                        currentOnHit(hit, position)
                    }

                    override fun onTransform(focus: Offset, pan: Offset, zoom: Float) = cameraState.move {
                        val panned = currentViewport.pan(it, pan.x, pan.y)
                        currentViewport.zoomTo(panned, panned.zoom * zoom, focus.x + pan.x, focus.y + pan.y)
                    }

                    override fun onFling(velocity: Velocity) = cameraState.fling(currentViewport, velocity)

                    override fun onDoubleTap(position: Offset) =
                        cameraState.zoomBy(currentViewport, DOUBLE_TAP_ZOOM, position)

                    override fun onTwoFingerTap(position: Offset) =
                        cameraState.zoomBy(currentViewport, 1 / DOUBLE_TAP_ZOOM, position)
                })
            }
    ) {
        drawRect(colors.ocean)

        val camera = cameraState.camera
        val scale = viewport.scale(camera.zoom)
        val view = MapRect(
            left = viewport.toMapX(camera, 0f),
            top = viewport.toMapY(camera, 0f),
            right = viewport.toMapX(camera, size.width),
            bottom = viewport.toMapY(camera, size.height),
        )
        // Neighbouring copies of the world come into view near the date line.
        for (copy in -1..1) {
            val shift = copy * WorldMap.WIDTH
            val visible = shapes.filter { it.shape.detail.bounds.overlaps(view, shift) }
            if (visible.isEmpty()) continue
            withTransform({
                translate(viewport.toViewX(camera, shift), viewport.toViewY(camera, 0f))
                scale(scale, scale, pivot = Offset.Zero)
            }) {
                drawShapes(visible, scale, learnedIds, selectedId, colors)
            }
            with(labels) {
                draw(
                    scale = scale,
                    toView = { x, y ->
                        Offset(viewport.toViewX(camera, x + shift), viewport.toViewY(camera, y))
                    },
                    learnedIds = learnedIds,
                    selectedId = selectedId,
                    colors = colors,
                )
            }
        }
    }
}

private fun DrawScope.drawShapes(
    shapes: List<ShapePaths>,
    scale: Float,
    learnedIds: Set<Int>,
    selectedId: Int?,
    colors: MapColors,
) {
    // Widths are divided by the scale so lines stay thin however far in the map is zoomed.
    val border = Stroke(borderWidth.toPx() / scale, join = StrokeJoin.Round)
    val selection = Stroke(selectionWidth.toPx() / scale, join = StrokeJoin.Round)

    // All borders go on after all land, so that no country covers half of its neighbour's line.
    shapes.forEach { drawPath(it.fill(scale), it.shape.landColor(learnedIds, colors)) }
    shapes.forEach { drawPath(it.border(scale), colors.border, style = border) }
    shapes.find { it.shape.countryId != null && it.shape.countryId == selectedId }
        ?.let { drawPath(it.border(scale), colors.selection, style = selection) }
}

private fun MapShape.landColor(learnedIds: Set<Int>, colors: MapColors) = when {
    color == null -> colors.ice
    countryId == null -> colors.unnamedLand
    countryId in learnedIds -> colors.learnedLand[color]
    else -> colors.land[color]
}

private fun MapRect.overlaps(view: MapRect, shift: Float) =
    left + shift < view.right && right + shift > view.left && top < view.bottom && bottom > view.top

private class ShapePaths(val shape: MapShape) {
    private val overview = OutlinePaths(shape.overview)
    private val detail by lazy(LazyThreadSafetyMode.NONE) { OutlinePaths(shape.detail) }

    fun fill(scale: Float) = level(scale).fill
    fun border(scale: Float) = level(scale).border

    /** Below one pixel per map unit the simplified outline looks the same and draws much faster. */
    private fun level(scale: Float) = if (scale < 1f) overview else detail
}

private class OutlinePaths(outline: Outline) {
    val fill = Path().apply {
        fillType = PathFillType.EvenOdd
        for (ring in outline.rings) {
            moveTo(ring[0], ring[1])
            for (i in 2 until ring.size step 2) lineTo(ring[i], ring[i + 1])
            close()
        }
    }

    /** The same outline without the cut where the source data splits countries at the date line. */
    val border: Path = if (outline.rings.none { ring -> (ring.indices step 2).any { isCut(ring[it]) } }) fill
    else Path().apply {
        for (ring in outline.rings) {
            var previous = ring.size - 2
            moveTo(ring[previous], ring[previous + 1])
            for (i in ring.indices step 2) {
                if (isCut(ring[previous]) && isCut(ring[i])) moveTo(ring[i], ring[i + 1])
                else lineTo(ring[i], ring[i + 1])
                previous = i
            }
        }
    }

    private fun isCut(x: Float) = kotlin.math.abs(kotlin.math.abs(x) - WorldMap.WIDTH / 2) < 0.6f
}
