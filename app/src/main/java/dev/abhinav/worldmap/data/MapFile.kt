package dev.abhinav.worldmap.data

import dev.abhinav.worldmap.domain.MapRect
import dev.abhinav.worldmap.domain.MapShape
import dev.abhinav.worldmap.domain.Outline
import dev.abhinav.worldmap.domain.WorldMap
import dev.abhinav.worldmap.domain.WorldMap.Companion.projectX
import dev.abhinav.worldmap.domain.WorldMap.Companion.projectY
import kotlinx.serialization.Serializable

/** `map.json`, as written by `scripts/export-assets.cjs`, which describes the format. */
@Serializable
class MapFile(private val shapes: List<Shape>) {

    @Serializable
    class Shape(
        val id: Int?,
        val color: Int,
        val label: IntArray,
        val bounds: IntArray,
        val overview: List<IntArray>,
        val detail: List<IntArray>,
    )

    fun toWorldMap() = WorldMap(
        shapes.map { shape ->
            val (west, south, east, north) = shape.bounds
            MapShape(
                countryId = shape.id,
                color = shape.color.takeIf { it >= 0 },
                labelX = projectX(degrees(shape.label[0])),
                labelY = projectY(degrees(shape.label[1])),
                frame = MapRect(
                    left = projectX(degrees(west)),
                    top = projectY(degrees(north)),
                    right = projectX(degrees(east)),
                    bottom = projectY(degrees(south)),
                ),
                overview = Outline(shape.overview.map(::decodeRing)),
                detail = Outline(shape.detail.map(::decodeRing)),
            )
        }
    )

    private fun decodeRing(deltas: IntArray): FloatArray {
        val ring = FloatArray(deltas.size)
        var longitude = 0
        var latitude = 0
        for (i in deltas.indices step 2) {
            longitude += deltas[i]
            latitude += deltas[i + 1]
            ring[i] = projectX(degrees(longitude))
            ring[i + 1] = projectY(degrees(latitude))
        }
        return ring
    }

    private fun degrees(thousandths: Int): Float = thousandths / 1000f
}
