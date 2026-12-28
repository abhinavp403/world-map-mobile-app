package dev.abhinav.worldmap.ui.map

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Velocity
import dev.abhinav.worldmap.domain.MapCamera
import dev.abhinav.worldmap.domain.MapViewport
import dev.abhinav.worldmap.domain.towards
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * The camera, and the animations that move it. Anything the user does takes over from whatever is
 * running.
 *
 * Read [camera] only while drawing or handling input, so that moving the map redraws it without
 * recomposing anything.
 */
@Stable
class MapCameraState(initial: MapCamera, private val scope: CoroutineScope) {

    var camera: MapCamera by mutableStateOf(initial)
        private set

    private var animation: Job? = null

    fun stop() {
        animation?.cancel()
    }

    fun move(change: (MapCamera) -> MapCamera) {
        stop()
        camera = change(camera)
    }

    /** Glides on after the finger lifts, slowing down. */
    fun fling(viewport: MapViewport, velocity: Velocity) {
        stop()
        animation = scope.launch {
            var last = Offset.Zero
            AnimationState<Offset, AnimationVector2D>(
                typeConverter = Offset.VectorConverter,
                initialValue = Offset.Zero,
                initialVelocityVector = AnimationVector2D(velocity.x, velocity.y),
            ).animateDecay(exponentialDecay(frictionMultiplier = 1.4f)) {
                val step = value - last
                last = value
                camera = viewport.pan(camera, step.x, step.y)
            }
        }
    }

    fun zoomBy(viewport: MapViewport, factor: Float, focus: Offset) {
        val target = camera.zoom * factor
        animateFrom(ZOOM_MS) { start, fraction ->
            val zoom = start.zoom + (target - start.zoom) * fraction
            viewport.zoomTo(start, zoom, focus.x, focus.y)
        }
    }

    fun flyTo(target: MapCamera, durationMs: Int = FLY_MS) =
        animateFrom(durationMs) { start, fraction -> start.towards(target, fraction) }

    /** Brings the camera back inside the limits after the viewport has changed. */
    fun settle(viewport: MapViewport) {
        val target = viewport.clamp(camera)
        if (target != camera && animation?.isActive != true) flyTo(target, ZOOM_MS)
    }

    private fun animateFrom(durationMs: Int, frame: (start: MapCamera, fraction: Float) -> MapCamera) {
        stop()
        val start = camera
        animation = scope.launch {
            animate(0f, 1f, animationSpec = tween(durationMs, easing = FastOutSlowInEasing)) { fraction, _ ->
                camera = frame(start, fraction)
            }
        }
    }

    private companion object {
        const val ZOOM_MS = 300
        const val FLY_MS = 900
    }
}

@Composable
fun rememberMapCameraState(): MapCameraState {
    val scope = rememberCoroutineScope()
    return rememberSaveable(
        saver = listSaver(
            save = { with(it.camera) { listOf(zoom, centerX, centerY) } },
            restore = { (zoom, x, y) -> MapCameraState(MapCamera(zoom, x, y), scope) },
        )
    ) { MapCameraState(MapCamera(), scope) }
}
