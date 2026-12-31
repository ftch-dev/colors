package dev.ftch.colors

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.layout.registerOnLayoutRectChanged
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.runtime.withFrameNanos
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal data class GradientElement(
    val palette: Palette,
    val shape: Shape,
    val enabled: Boolean,
    val interactionSource: InteractionSource?,
) : ModifierNodeElement<GradientNode>() {
    override fun create() = GradientNode(palette, shape, enabled, interactionSource)

    override fun update(node: GradientNode) = node.update(palette, shape, enabled, interactionSource)

    override fun InspectorInfo.inspectableProperties() {
        name = "gradient"
        properties["palette"] = palette
        properties["shape"] = shape
        properties["enabled"] = enabled
        properties["interactionSource"] = interactionSource
    }
}

/**
 * Runs its own small loop: a frame moves the springs and asks for a new drawing, and nothing else.
 * No composition, no layout, no snapshot state.
 */
internal class GradientNode(
    palette: Palette,
    private var shape: Shape,
    private var enabled: Boolean,
    private var interactionSource: InteractionSource?,
) : Modifier.Node(), DrawModifierNode, PointerInputModifierNode, CompositionLocalConsumerModifierNode {
    private val silk = Silk(palette, isVivid = enabled)

    private var isVisible = true
    private var isPointerDown = false
    private var hasPress = false

    private var loop: Job? = null
    private var interactions: Job? = null
    private var visibility: DelegatableNode.RegistrationHandle? = null
    private val nudges = Channel<Unit>(Channel.CONFLATED)
    private val fading = Paint()

    override val shouldAutoInvalidate: Boolean get() = false

    override fun onAttach() {
        visibility = registerOnLayoutRectChanged(throttleMillis = 0, debounceMillis = 0) { bounds ->
            val wasVisible = isVisible
            isVisible = bounds.fractionVisibleInWindow() > 0f
            if (isVisible && !wasVisible) wake()
        }
        listen()
        wake()
    }

    override fun onDetach() {
        visibility?.unregister()
        visibility = null
        loop = null
        interactions = null
        silk.hover.snap(0f)
        silk.press.snap(0f)
        silk.focus.snap(0f)
    }

    fun update(palette: Palette, shape: Shape, enabled: Boolean, interactionSource: InteractionSource?) {
        if (palette != silk.palette) silk.palette = palette
        this.shape = shape
        if (enabled != this.enabled) {
            this.enabled = enabled
            silk.vividness.target = if (enabled) 1f else 0f
            if (!enabled) silk.hover.target = 0f
        }
        if (interactionSource != this.interactionSource) {
            this.interactionSource = interactionSource
            listen()
        }
        invalidateDraw()
        wake()
    }

    private fun listen() {
        interactions?.cancel()
        val source = interactionSource ?: return
        interactions = coroutineScope.launch {
            source.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> press(interaction.pressPosition)
                    is PressInteraction.Release, is PressInteraction.Cancel -> release()
                    // Like :focus-visible, a click with the mouse leaves no ring.
                    is FocusInteraction.Focus -> {
                        val byKeyboard = currentValueOf(LocalInputModeManager).inputMode == InputMode.Keyboard
                        silk.focus.target = if (byKeyboard && !isPointerDown) 1f else 0f
                    }
                    is FocusInteraction.Unfocus -> silk.focus.target = 0f
                }
                wake()
            }
        }
    }

    private fun press(position: Offset) {
        hasPress = true
        silk.press.target = 1f
        silk.pressAt(position.takeIf { it.isSpecified })
    }

    private fun release() {
        hasPress = false
    }

    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
        if (pass != PointerEventPass.Main || !enabled) return
        val change = pointerEvent.changes.firstOrNull() ?: return
        val isTouch = change.type == PointerType.Touch
        when (pointerEvent.type) {
            PointerEventType.Enter, PointerEventType.Move -> {
                silk.pointTo(change.position)
                if (!isTouch || change.pressed) silk.hover.target = 1f
            }
            PointerEventType.Press -> {
                isPointerDown = true
                silk.pointTo(change.position)
                silk.hover.target = 1f
                if (interactionSource == null) press(change.position)
            }
            PointerEventType.Release -> {
                isPointerDown = false
                if (isTouch) silk.hover.target = 0f
                if (interactionSource == null) release()
            }
            PointerEventType.Exit -> silk.hover.target = 0f
        }
        wake()
    }

    override fun onCancelPointerInput() {
        isPointerDown = false
        silk.hover.target = 0f
        if (interactionSource == null) release()
        wake()
    }

    /** Starts the loop, or lets it hurry if it was resting. */
    private fun wake() {
        if (!isAttached) return
        nudges.trySend(Unit)
        if (loop?.isActive == true) return
        loop = coroutineScope.launch {
            var last = withFrameNanos { it }
            while (isActive) {
                val scale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
                silk.still = scale == 0f || systemReducesMotion()
                val now = withFrameNanos { now ->
                    val seconds = min((now - last) / 1e9f, LONGEST_FRAME) / if (scale > 0f) scale else 1f
                    step(seconds)
                    invalidateDraw()
                    now
                }
                last = now
                if (silk.isMoving) continue
                if (!isVisible || silk.still || !enabled) break
                nudges.tryReceive()
                // Drifting is slow enough for half the frames.
                withTimeoutOrNull(RESTING_FRAME) { nudges.receive() }
            }
        }
    }

    private fun step(seconds: Float) {
        if (!hasPress && silk.sincePress > SHORTEST_PRESS) silk.press.target = 0f
        silk.step(seconds)
    }

    override fun ContentDrawScope.draw() {
        if (size.isEmpty()) return drawContent()
        silk.fit(size, shape, this, layoutDirection)
        val shrink = 1f - silk.press.value * min(PRESS_DEPTH, 5.dp.toPx() / max(size.width, size.height))
        val opacity = lerp(DISABLED_OPACITY, 1f, silk.vividness.value.coerceIn(0f, 1f))
        withTransform({ if (interactionSource != null) scale(shrink, shrink) }) {
            if (opacity < 1f) {
                fading.alpha = opacity
                drawIntoCanvas { it.saveLayer(size.toRect().inflate(1.dp.toPx()), fading) }
            }
            with(silk) { drawSurface() }
            this@draw.drawContent()
            if (opacity < 1f) drawIntoCanvas { it.restore() }
            with(silk) { drawFocus() }
        }
    }

    private companion object {
        const val LONGEST_FRAME = 1f / 20f
        const val RESTING_FRAME = 24L
        const val SHORTEST_PRESS = 0.09f
        const val PRESS_DEPTH = 0.04f
        const val DISABLED_OPACITY = 0.7f
    }
}
