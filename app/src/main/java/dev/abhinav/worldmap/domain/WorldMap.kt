package dev.abhinav.worldmap.domain

import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.tan

/** The map in Mercator projection. x grows east from Greenwich, y grows south from the equator. */
class WorldMap(val shapes: List<MapShape>) {
    companion object {
        private const val UNITS_PER_RADIAN = 1000.0

        /** Once around the equator, after which the map repeats. */
        const val WIDTH = (2 * PI * UNITS_PER_RADIAN).toFloat()

        /** How far north and south the map can be scrolled. */
        val TOP = projectY(84f)
        val BOTTOM = projectY(-72f)

        fun projectX(longitude: Float): Float = (Math.toRadians(longitude.toDouble()) * UNITS_PER_RADIAN).toFloat()

        fun projectY(latitude: Float): Float =
            (-ln(tan(PI / 4 + Math.toRadians(latitude.toDouble()) / 2)) * UNITS_PER_RADIAN).toFloat()

        /** The same place, on the copy of the map that has Greenwich in the middle. */
        fun wrapX(x: Float): Float = (x + WIDTH / 2).mod(WIDTH) - WIDTH / 2
    }
}

class MapShape(
    /** Null for territories that aren't in the country list; they are drawn grey and not tappable. */
    val countryId: Int?,
    /** Index into the map's colours, chosen so that no two neighbours match. Null for ice. */
    val color: Int?,
    val labelX: Float,
    val labelY: Float,
    /** The main landmass, without distant overseas parts: what to show when looking for this place. */
    val frame: MapRect,
    /** Simplified, for when much of the world is on screen. */
    val overview: Outline,
    val detail: Outline,
)

/** Rings of `x, y` pairs. A ring inside another one is a hole. */
class Outline(val rings: List<FloatArray>) {
    val bounds: MapRect = MapRect(
        left = rings.minOf { ring -> (ring.indices step 2).minOf { ring[it] } },
        top = rings.minOf { ring -> (1 until ring.size step 2).minOf { ring[it] } },
        right = rings.maxOf { ring -> (ring.indices step 2).maxOf { ring[it] } },
        bottom = rings.maxOf { ring -> (1 until ring.size step 2).maxOf { ring[it] } },
    )
}

data class MapRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2
    val centerY: Float get() = (top + bottom) / 2
}
