package dev.ftch.colors.internal

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.CacheDrawModifierNode
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isOutOfBounds
import androidx.compose.ui.layout.registerOnLayoutRectChanged
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntSize
import dev.ftch.colors.Palette
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

internal data class GradientElement(
    private val palette: Palette,
    private val enabled: Boolean,
) : ModifierNodeElement<GradientNode>() {
    override fun create() = GradientNode(palette, enabled)

    override fun update(node: GradientNode) = node.update(palette, enabled)

    override fun InspectorInfo.inspectableProperties() {
        name = "gradient"
        properties["palette"] = palette
        properties["enabled"] = enabled
    }
}

internal class GradientNode(
    private var palette: Palette,
    enabled: Boolean,
) : DelegatingNode(), PointerInputModifierNode {
    private var enabled by mutableStateOf(enabled)
    private var isVisible by mutableStateOf(true)

    private var time by mutableFloatStateOf(0f)
    private val saturation = Animatable(if (enabled) 1f else 0f)
    private val hover = Animatable(0f)
    private val press = Animatable(0f)
    private val pointer = Animatable(Offset.Zero, Offset.VectorConverter)
    private val rippleTime = Animatable(GradientRenderer.RIPPLE_SECONDS)
    private var rippleCenter = Offset.Zero

    private val drawing = delegate(CacheDrawModifierNode { cacheDrawing() })
    private var visibilityHandle: DelegatableNode.RegistrationHandle? = null

    override fun onAttach() {
        visibilityHandle = registerOnLayoutRectChanged(throttleMillis = 0, debounceMillis = 0) { bounds ->
            isVisible = bounds.fractionVisibleInWindow() > 0f
        }
        coroutineScope.launch {
            snapshotFlow { enabled && isVisible }.collectLatest { if (it) drift() }
        }
        coroutineScope.launch {
            // A node can come back after it was detached, for example in a lazy list.
            hover.snapTo(0f)
            press.snapTo(0f)
            rippleTime.snapTo(GradientRenderer.RIPPLE_SECONDS)
            snapshotFlow { enabled }.collectLatest { saturation.animateTo(if (it) 1f else 0f) }
        }
    }

    override fun onDetach() {
        visibilityHandle?.unregister()
        visibilityHandle = null
    }

    fun update(palette: Palette, enabled: Boolean) {
        this.palette = palette
        this.enabled = enabled
        if (!enabled) onCancelPointerInput()
        drawing.invalidateDrawCache()
    }

    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
        if (!enabled || pass != PointerEventPass.Final) return
        val change = pointerEvent.changes.first()
        when (pointerEvent.type) {
            PointerEventType.Enter, PointerEventType.Move ->
                if (change.isConsumed) onCancelPointerInput() else follow(change.position)
            PointerEventType.Press -> {
                follow(change.position)
                press.launchTo(1f)
                startRipple(change.position)
            }
            PointerEventType.Release -> {
                press.launchTo(0f)
                val isAway = change.type != PointerType.Mouse || change.isOutOfBounds(bounds, Size.Zero)
                if (isAway) hover.launchTo(0f)
            }
            PointerEventType.Exit -> hover.launchTo(0f)
        }
    }

    override fun onCancelPointerInput() {
        hover.launchTo(0f)
        press.launchTo(0f)
    }

    private fun follow(position: Offset) {
        coroutineScope.launch {
            // Without this, the light would fly in from where the last pointer left.
            if (hover.value == 0f) pointer.snapTo(position)
            pointer.animateTo(position, PointerSpring)
        }
        hover.launchTo(1f)
    }

    private fun startRipple(position: Offset) {
        rippleCenter = position
        coroutineScope.launch {
            rippleTime.snapTo(0f)
            val seconds = GradientRenderer.RIPPLE_SECONDS
            rippleTime.animateTo(seconds, tween((seconds * 1000).toInt(), easing = LinearEasing))
        }
    }

    /** Lets the time go on until it is cancelled. A slow movement doesn't need every frame. */
    private suspend fun drift() {
        val motionScale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
        if (motionScale == 0f || isReduceMotionEnabled()) return
        var last = withInfiniteAnimationFrameNanos { it }
        while (true) {
            delay(DRIFT_INTERVAL_MILLIS)
            val now = withInfiniteAnimationFrameNanos { it }
            time += (now - last) / 1e9f
            last = now
        }
    }

    private fun CacheDrawScope.cacheDrawing(): DrawResult {
        if (size.isEmpty()) return onDrawBehind {}
        val renderer = GradientRenderer(size, density)
        return onDrawBehind {
            val frame = GradientFrame(
                time = time,
                pointer = pointer.value,
                pointerVelocity = pointer.velocity,
                hover = hover.value,
                press = press.value,
                rippleCenter = rippleCenter,
                rippleTime = rippleTime.value,
            )
            val colorMatrix = ColorMatrix().apply { setToSaturation(saturation.value) }
            with(renderer) { draw(palette.ramp, frame, ColorFilter.colorMatrix(colorMatrix)) }
        }
    }

    private fun Animatable<Float, AnimationVector1D>.launchTo(target: Float) {
        if (isAttached) coroutineScope.launch { if (targetValue != target) animateTo(target) }
    }

    private companion object {
        const val DRIFT_INTERVAL_MILLIS = 24L
        val PointerSpring = spring<Offset>(dampingRatio = 0.9f, stiffness = 700f)
    }
}
