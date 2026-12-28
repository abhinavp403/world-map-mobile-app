package dev.abhinav.worldmap.domain

import dev.abhinav.worldmap.TestWorld
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MapCameraTest {

    private val phone = MapViewport(1080f, 2200f)
    private val tablet = MapViewport(2560f, 1600f)

    @Test
    fun `the map always covers the view from top to bottom`() {
        for (viewport in listOf(phone, tablet)) {
            for (zoom in listOf(1f, 3f, 24f)) {
                for (dy in listOf(-1e6f, 0f, 1e6f)) {
                    val camera = viewport.pan(viewport.zoomTo(MapCamera(), zoom), 0f, dy)
                    assertTrue(viewport.toViewY(camera, WorldMap.TOP) <= 0.1f)
                    assertTrue(viewport.toViewY(camera, WorldMap.BOTTOM) >= viewport.height - 0.1f)
                }
            }
        }
    }

    @Test
    fun `sideways the map goes round`() {
        val turn = WorldMap.WIDTH * phone.scale(1f)
        assertEquals(MapCamera().centerX, phone.pan(MapCamera(), turn, 0f).centerX, 0.5f)
    }

    @Test
    fun `zooming keeps the point under the fingers in place`() {
        val before = phone.zoomTo(MapCamera(), 2f)
        val after = phone.zoomTo(before, 5f, focusX = 700f, focusY = 900f)

        assertEquals(phone.toMapX(before, 700f), phone.toMapX(after, 700f), 0.1f)
        assertEquals(phone.toMapY(before, 900f), phone.toMapY(after, 900f), 0.1f)
    }

    @Test
    fun `zoom has limits`() {
        assertEquals(MapCamera.MIN_ZOOM, phone.zoomTo(MapCamera(), 0.2f).zoom)
        assertEquals(MapCamera.MAX_ZOOM, phone.zoomTo(MapCamera(), 500f).zoom)
    }

    @Test
    fun `every country can be framed clear of the search bar and the country sheet`() {
        val sheet = 600f
        val search = 250f
        val viewport = phone.copy(bottomInset = sheet)
        for (shape in TestWorld.map.shapes.filter { it.countryId != null }) {
            val camera = viewport.framing(shape.frame, topInset = search)
            val y = viewport.toViewY(camera, shape.frame.centerY)
            val x = phone.width / 2 + WorldMap.wrapX(shape.frame.centerX - camera.centerX) * viewport.scale(camera.zoom)

            assertTrue("${shape.countryId} at $y", y in search..phone.height - sheet)
            assertEquals(phone.width / 2, x, 1f)
        }
    }

    @Test
    fun `flying starts and ends in the right place and takes the short way round`() {
        val japan = MapCamera(zoom = 4f, centerX = WorldMap.projectX(140f), centerY = 0f)
        val alaska = MapCamera(zoom = 9f, centerX = WorldMap.projectX(-150f), centerY = -500f)

        assertEquals(japan, japan.towards(alaska, 0f))
        val end = japan.towards(alaska, 1f)
        assertEquals(alaska.zoom, end.zoom, 0.01f)
        assertEquals(alaska.centerX, WorldMap.wrapX(end.centerX), 0.5f)
        assertEquals(alaska.centerY, end.centerY, 0.5f)
        assertTrue(abs(japan.towards(alaska, 0.5f).centerX - japan.centerX) < WorldMap.WIDTH / 4)
    }
}
