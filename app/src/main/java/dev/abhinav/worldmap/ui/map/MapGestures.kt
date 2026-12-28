package dev.abhinav.worldmap.ui.map

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot

interface MapGestureListener {
    fun onTouch()
    fun onTap(position: Offset)
    fun onTransform(focus: Offset, pan: Offset, zoom: Float)
    fun onFling(velocity: Velocity)
    fun onDoubleTap(position: Offset)
    fun onTwoFingerTap(position: Offset)
}

/**
 * The gestures people know from other Android map apps: drag and fling, pinch, double-tap to zoom
 * in, two-finger tap to zoom out, and double-tap-and-drag to zoom with one finger.
 */
suspend fun PointerInputScope.detectMapGestures(listener: MapGestureListener) = awaitEachGesture {
    val down = awaitFirstDown()
    listener.onTouch()
    when (val result = trackFingers(down, listener)) {
        TouchResult.Tap -> {
            val second = withTimeoutOrNull(viewConfiguration.doubleTapTimeoutMillis) { awaitFirstDown() }
            if (second == null) listener.onTap(down.position)
            else if (!dragToZoom(second, listener)) listener.onDoubleTap(second.position)
        }
        is TouchResult.TwoFingerTap -> listener.onTwoFingerTap(result.position)
        is TouchResult.Drag -> if (result.velocity != Velocity.Zero) listener.onFling(result.velocity)
    }
}

private sealed interface TouchResult {
    data object Tap : TouchResult
    data class TwoFingerTap(val position: Offset) : TouchResult
    data class Drag(val velocity: Velocity) : TouchResult
}

private suspend fun AwaitPointerEventScope.trackFingers(
    down: PointerInputChange,
    listener: MapGestureListener,
): TouchResult {
    val slop = viewConfiguration.touchSlop
    val velocity = VelocityTracker()
    var fingers = 1
    var mostFingers = 1
    var twoFingerPosition = down.position
    var travelled = Offset.Zero
    var stretched = 1f
    var moving = false

    while (true) {
        val event = awaitPointerEvent()
        val pressed = event.changes.filter { it.pressed }
        if (pressed.isEmpty()) break

        if (pressed.size != fingers) {
            // The first finger down again after a pinch hasn't been flung.
            velocity.resetTracking()
            fingers = pressed.size
        }
        mostFingers = maxOf(mostFingers, fingers)
        val focus = event.calculateCentroid(useCurrent = false)
        if (fingers == 2 && !moving) twoFingerPosition = focus

        val pan = event.calculatePan()
        val zoom = event.calculateZoom()
        if (!moving) {
            travelled += pan
            stretched *= zoom
            val stretch = abs(1 - stretched) * event.calculateCentroidSize(useCurrent = false)
            moving = travelled.getDistance() > slop || stretch > slop
        }
        if (moving) {
            if (focus != Offset.Unspecified) listener.onTransform(focus, pan, zoom)
            if (fingers == 1) velocity.addPosition(pressed[0].uptimeMillis, pressed[0].position)
            event.changes.forEach { if (it.positionChanged()) it.consume() }
        }
    }
    return when {
        moving -> TouchResult.Drag(
            velocity.calculateVelocity().takeIf { hypot(it.x, it.y) > MIN_FLING_SPEED } ?: Velocity.Zero
        )
        mostFingers == 1 -> TouchResult.Tap
        else -> TouchResult.TwoFingerTap(twoFingerPosition)
    }
}

/** Handles the second touch of a double tap. Returns false if it was let go without dragging. */
private suspend fun AwaitPointerEventScope.dragToZoom(
    down: PointerInputChange,
    listener: MapGestureListener,
): Boolean {
    var dragging = false
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
        if (change == null || !change.pressed) return dragging
        if (!dragging) dragging = abs(change.position.y - down.position.y) > viewConfiguration.touchSlop
        if (dragging) {
            val zoom = exp(change.positionChange().y / DRAG_ZOOM_DISTANCE.toPx())
            listener.onTransform(down.position, Offset.Zero, zoom)
            change.consume()
        }
    }
}

/** How far a finger moves to change the zoom by a factor of e. */
private val DRAG_ZOOM_DISTANCE = 140.dp

/** Pixels per second. */
private const val MIN_FLING_SPEED = 150f
