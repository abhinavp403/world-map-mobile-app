package dev.abhinav.worldmap.domain

import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * What the map is showing: the point in the middle of the view, and the zoom. Holding a map point
 * rather than a pixel offset keeps the same place in view when the window is resized or rotated.
 */
data class MapCamera(
    val zoom: Float = MIN_ZOOM,
    val centerX: Float = WorldMap.projectX(15f),
    val centerY: Float = WorldMap.projectY(25f),
) {
    companion object {
        const val MIN_ZOOM = 1f
        const val MAX_ZOOM = 24f
    }
}

/**
 * Converts between view pixels and map units. At 1x the map covers the whole view, so there is
 * never empty space around it; sideways it goes round and round.
 *
 * [bottomInset] is how much of the view a panel covers. The map can be pulled up by that much more,
 * so that places in the far south can still be brought out from under it.
 */
data class MapViewport(val width: Float, val height: Float, val bottomInset: Float = 0f) {

    private val coverScale = max(width / WorldMap.WIDTH, height / (WorldMap.BOTTOM - WorldMap.TOP))

    /** Pixels per map unit. */
    fun scale(zoom: Float): Float = coverScale * zoom

    fun toMapX(camera: MapCamera, viewX: Float): Float = camera.centerX + (viewX - width / 2) / scale(camera.zoom)
    fun toMapY(camera: MapCamera, viewY: Float): Float = camera.centerY + (viewY - height / 2) / scale(camera.zoom)
    fun toViewX(camera: MapCamera, mapX: Float): Float = width / 2 + (mapX - camera.centerX) * scale(camera.zoom)
    fun toViewY(camera: MapCamera, mapY: Float): Float = height / 2 + (mapY - camera.centerY) * scale(camera.zoom)

    fun pan(camera: MapCamera, dx: Float, dy: Float): MapCamera = clamp(
        camera.copy(
            centerX = camera.centerX - dx / scale(camera.zoom),
            centerY = camera.centerY - dy / scale(camera.zoom),
        )
    )

    /** Zooms while the map point under ([focusX], [focusY]) stays put. */
    fun zoomTo(
        camera: MapCamera,
        zoom: Float,
        focusX: Float = width / 2,
        focusY: Float = height / 2,
    ): MapCamera {
        val newZoom = zoom.coerceIn(MapCamera.MIN_ZOOM, MapCamera.MAX_ZOOM)
        return clamp(
            MapCamera(
                zoom = newZoom,
                centerX = toMapX(camera, focusX) - (focusX - width / 2) / scale(newZoom),
                centerY = toMapY(camera, focusY) - (focusY - height / 2) / scale(newZoom),
            )
        )
    }

    /** The camera that shows [frame] comfortably inside the part of the view left by the insets. */
    fun framing(frame: MapRect, topInset: Float, leftInset: Float = 0f): MapCamera {
        val roomX = (width - leftInset) * FRAME_FILL
        val roomY = (height - topInset - bottomInset) * FRAME_FILL
        val fit = min(roomX / frame.width, roomY / frame.height) / coverScale
        val zoom = fit.coerceIn(MapCamera.MIN_ZOOM, MAX_FRAMING_ZOOM)
        return clamp(
            MapCamera(
                zoom = zoom,
                centerX = frame.centerX - leftInset / 2 / scale(zoom),
                centerY = frame.centerY + (bottomInset - topInset) / 2 / scale(zoom),
            )
        )
    }

    fun clamp(camera: MapCamera): MapCamera {
        val halfHeight = height / 2 / scale(camera.zoom)
        val highest = WorldMap.TOP + halfHeight
        val lowest = WorldMap.BOTTOM - halfHeight + bottomInset / scale(camera.zoom)
        return camera.copy(
            centerX = WorldMap.wrapX(camera.centerX),
            centerY = camera.centerY.coerceIn(highest, max(highest, lowest)),
        )
    }

    private companion object {
        const val FRAME_FILL = 0.7f

        /** Close enough to pick out an island state, while keeping some surroundings in view. */
        const val MAX_FRAMING_ZOOM = 14f
    }
}

/**
 * A point on the way from this camera to [target], with [fraction] from 0 to 1.
 *
 * Position follows zoom, so that zooming in looks like closing in on one spot instead of sliding
 * across the map while it grows. Sideways it takes the shorter way round.
 */
fun MapCamera.towards(target: MapCamera, fraction: Float): MapCamera {
    val newZoom = zoom * (target.zoom / zoom).pow(fraction)
    val moved = if (kotlin.math.abs(ln(target.zoom / zoom)) < 0.05f) fraction
    else (1 / zoom - 1 / newZoom) / (1 / zoom - 1 / target.zoom)
    return MapCamera(
        zoom = newZoom,
        centerX = centerX + WorldMap.wrapX(target.centerX - centerX) * moved,
        centerY = centerY + (target.centerY - centerY) * moved,
    )
}
