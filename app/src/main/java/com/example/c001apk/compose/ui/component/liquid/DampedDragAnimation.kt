// 改编自 BoxProxy c283e77d（GPL-3.0），来源见 THIRD_PARTY_PORTS.md。
package com.example.c001apk.compose.ui.component.liquid

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.MutatorMutex
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import com.example.c001apk.compose.ui.component.liquid.inspectDragGestures
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

class DampedDragAnimation(
    private val animationScope: CoroutineScope,
    val initialValue: Float,
    val valueRange: ClosedRange<Float>,
    val visibilityThreshold: Float,
    val initialScale: Float,
    val pressedScale: () -> Float,
    val canDrag: (Offset) -> Boolean = { true },
    val onDragStarted: DampedDragAnimation.(position: Offset) -> Unit,
    val onDragStopped: DampedDragAnimation.() -> Unit,
    val onDragCancelled: DampedDragAnimation.() -> Unit = onDragStopped,
    val onDrag: DampedDragAnimation.(size: IntSize, dragAmount: Offset) -> Unit,
) {
    private val valueAnimationSpec = spring(1f, 1000f, visibilityThreshold)
    private val velocityAnimationSpec = spring(0.5f, 300f, visibilityThreshold * 10f)
    private val pressProgressAnimationSpec = spring(1f, 1000f, 0.001f)
    private val scaleXAnimationSpec = spring(0.6f, 250f, 0.001f)
    private val scaleYAnimationSpec = spring(0.7f, 250f, 0.001f)

    private val valueAnimation = Animatable(initialValue, visibilityThreshold)
    private val velocityAnimation = Animatable(0f, 5f)
    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val scaleXAnimation = Animatable(initialScale, 0.001f)
    private val scaleYAnimation = Animatable(initialScale, 0.001f)

    private val mutatorMutex = MutatorMutex()
    private val velocityTracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
    private var requestedValue = initialValue
    private var updateValueJob: Job? = null
    private var velocityJob: Job? = null

    val value: Float get() = valueAnimation.value
    val targetValue: Float get() = requestedValue
    val pressProgress: Float get() = pressProgressAnimation.value
    val scaleX: Float get() = scaleXAnimation.value
    val scaleY: Float get() = scaleYAnimation.value
    val velocity: Float get() = velocityAnimation.value

    fun modifier(gestureKey: Any? = Unit): Modifier = Modifier.pointerInput(this, gestureKey) {
        var dragging = false
        try {
            inspectDragGestures(
                onDragStart = { down ->
                    dragging = true
                    onDragStarted(down.position)
                    press()
                },
                onDragEnd = {
                    dragging = false
                    onDragStopped()
                    release()
                },
                onDragCancel = {
                    dragging = false
                    onDragCancelled()
                    release()
                }
            ) { change, dragAmount ->
                val position = change.position
                val previousPosition = change.previousPosition
                if (canDrag(position) && canDrag(previousPosition)) {
                    onDrag(size, dragAmount)
                }
            }
        } finally {
            // Restarting pointer input after a layout change cancels the coroutine directly;
            // the gesture inspector's ordinary onDragCancel callback is not invoked.
            if (dragging) {
                onDragCancelled()
                release()
            }
        }
    }

    fun press() {
        velocityTracker.resetTracking()
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(pressedScale(), scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(pressedScale(), scaleYAnimationSpec) }
        }
    }

    fun release() {
        animationScope.launch {
            awaitFrame()
            if (value != targetValue) {
                val threshold = (valueRange.endInclusive - valueRange.start) * 0.025f
                snapshotFlow { valueAnimation.value }
                    .filter { abs(it - valueAnimation.targetValue) < threshold }
                    .first()
            }
            launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(initialScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(initialScale, scaleYAnimationSpec) }
        }
    }

    fun updateValue(value: Float) {
        val targetValue = value.coerceIn(valueRange)
        requestedValue = targetValue
        updateValueJob?.cancel()
        updateValueJob = animationScope.launch {
            valueAnimation.animateTo(targetValue, valueAnimationSpec) {
                updateVelocity()
            }
        }
    }

    fun animateToValue(value: Float, animatePress: Boolean = true) {
        val targetValue = value.coerceIn(valueRange)
        requestedValue = targetValue
        animationScope.launch {
            mutatorMutex.mutate {
                if (animatePress) press()
                launch {
                    valueAnimation.animateTo(
                        targetValue,
                        if (animatePress) valueAnimationSpec else spring(),
                    )
                }
                if (velocity != 0f) {
                    velocityJob?.cancel()
                    velocityJob = launch { velocityAnimation.animateTo(0f, velocityAnimationSpec) }
                }
                release()
            }
        }
    }

    private fun updateVelocity() {
        velocityTracker.addPosition(System.currentTimeMillis(), Offset(value, 0f))
        val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-4f)
        val targetVelocity = velocityTracker.calculateVelocity().x / span
        velocityJob?.cancel()
        velocityJob = animationScope.launch { velocityAnimation.animateTo(targetVelocity, velocityAnimationSpec) }
    }
}
