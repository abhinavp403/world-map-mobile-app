package dev.abhinav.worldmap.domain

import kotlin.math.hypot

sealed interface MapHit {
    data class CountryHit(val countryId: Int) : MapHit

    /** Land that isn't in the country list. */
    data object Untappable : MapHit

    data object Ocean : MapHit
}

/**
 * Finds what is at a point, checking shapes last to first so the one drawn on top wins.
 *
 * Many countries are far smaller than a fingertip, so a point in open water picks the nearest
 * country whose outline is within [tolerance] map units.
 */
fun WorldMap.hitTest(x: Float, y: Float, tolerance: Float): MapHit {
    // Outlines can run a little past the date line, so the point is also tried one world over.
    val home = WorldMap.wrapX(x)
    val copies = floatArrayOf(home, home - WorldMap.WIDTH, home + WorldMap.WIDTH)

    for (shape in shapes.asReversed()) {
        if (copies.any { shape.detail.contains(it, y) }) {
            return shape.countryId?.let(MapHit::CountryHit) ?: MapHit.Untappable
        }
    }

    var nearest: Int? = null
    var nearestDistance = tolerance
    for (shape in shapes) {
        val id = shape.countryId ?: continue
        for (copy in copies) {
            if (!shape.detail.bounds.isWithin(nearestDistance, copy, y)) continue
            val distance = shape.detail.rings.minOf { distanceToRing(it, copy, y) }
            if (distance < nearestDistance) {
                nearestDistance = distance
                nearest = id
            }
        }
    }
    return nearest?.let(MapHit::CountryHit) ?: MapHit.Ocean
}

private fun MapRect.isWithin(distance: Float, x: Float, y: Float) =
    x >= left - distance && x <= right + distance && y >= top - distance && y <= bottom + distance

/** Even-odd test across all rings together, so a ring inside another one is a hole. */
private fun Outline.contains(x: Float, y: Float): Boolean {
    if (!bounds.isWithin(0f, x, y)) return false
    var inside = false
    for (ring in rings) {
        forEachEdge(ring) { x0, y0, x1, y1 ->
            if ((y0 > y) != (y1 > y) && x < (x1 - x0) * (y - y0) / (y1 - y0) + x0) inside = !inside
        }
    }
    return inside
}

private fun distanceToRing(ring: FloatArray, x: Float, y: Float): Float {
    var nearest = Float.POSITIVE_INFINITY
    forEachEdge(ring) { x0, y0, x1, y1 ->
        val dx = x1 - x0
        val dy = y1 - y0
        val lengthSquared = dx * dx + dy * dy
        val t = if (lengthSquared == 0f) 0f
        else (((x - x0) * dx + (y - y0) * dy) / lengthSquared).coerceIn(0f, 1f)
        nearest = minOf(nearest, hypot(x - (x0 + t * dx), y - (y0 + t * dy)))
    }
    return nearest
}

private inline fun forEachEdge(
    ring: FloatArray,
    action: (x0: Float, y0: Float, x1: Float, y1: Float) -> Unit,
) {
    var previous = ring.size - 2
    for (current in ring.indices step 2) {
        action(ring[previous], ring[previous + 1], ring[current], ring[current + 1])
        previous = current
    }
}
