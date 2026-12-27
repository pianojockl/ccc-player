package org.pianojockl.cccplayer.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private class TapState {
    var lastTapTime: Long = 0L
    var lastTapPosition: Offset = Offset.Zero
}

/**
 * One gesture detector for the whole player surface: drags, single taps (delayed
 * until a double tap can no longer arrive) and double taps. A single detector
 * avoids tap/drag detectors competing for the same down event.
 */
@Composable
fun Modifier.playerGestures(
    onTap: () -> Unit,
    onDoubleTap: (xFraction: Float) -> Unit,
    onDragStart: (startXFraction: Float) -> Unit,
    onDrag: (dxFraction: Float, dyFraction: Float) -> Unit,
    onDragEnd: (cancelled: Boolean) -> Unit,
): Modifier {
    val scope = rememberCoroutineScope()
    val tapState = remember { TapState() }
    var singleTapJob by remember { mutableStateOf<Job?>(null) }
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnDoubleTap by rememberUpdatedState(onDoubleTap)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)

    return this.then(
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                val width = size.width.toFloat().coerceAtLeast(1f)
                val height = size.height.toFloat().coerceAtLeast(1f)
                val doubleTapTimeout = viewConfiguration.doubleTapTimeoutMillis
                val touchSlop = viewConfiguration.touchSlop

                val down = awaitFirstDown(requireUnconsumed = false)
                val start = down.position
                val pointerId = down.id
                var total = Offset.Zero
                var dragging = false
                var dragFinished = false
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            if (dragging) {
                                dragFinished = true
                                currentOnDragEnd(false)
                            } else {
                                val upTime = change.uptimeMillis
                                val withinDoubleTap = tapState.lastTapTime > 0L &&
                                    upTime - tapState.lastTapTime <= doubleTapTimeout &&
                                    (start - tapState.lastTapPosition).getDistance() <= touchSlop * 4f
                                if (withinDoubleTap) {
                                    singleTapJob?.cancel()
                                    singleTapJob = null
                                    tapState.lastTapTime = 0L
                                    currentOnDoubleTap((start.x / width).coerceIn(0f, 1f))
                                } else {
                                    singleTapJob?.cancel()
                                    tapState.lastTapTime = upTime
                                    tapState.lastTapPosition = start
                                    val expectedTapTime = upTime
                                    singleTapJob = scope.launch {
                                        delay(doubleTapTimeout.toLong())
                                        if (tapState.lastTapTime == expectedTapTime) {
                                            tapState.lastTapTime = 0L
                                            currentOnTap()
                                        }
                                    }
                                }
                            }
                            break
                        }

                        total += change.position - change.previousPosition
                        if (!dragging && total.getDistance() > touchSlop) {
                            dragging = true
                            singleTapJob?.cancel()
                            singleTapJob = null
                            tapState.lastTapTime = 0L
                            currentOnDragStart((start.x / width).coerceIn(0f, 1f))
                        }
                        if (dragging) {
                            change.consume()
                            currentOnDrag(total.x / width, total.y / height)
                        }
                    }
                } finally {
                    if (dragging && !dragFinished) {
                        currentOnDragEnd(true)
                    }
                }
            }
        },
    )
}
