package dev.ftch.colors

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.registerOnLayoutRectChanged
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.Modifier
import androidx.compose.runtime.withFrameNanos
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** The place of a button's label. It is written while laying out and read while drawing. */
internal class LabelPlace {
    var coordinates: LayoutCoordinates? = null

    fun boundsIn(surface: LayoutCoordinates): Rect? =
        coordinates?.takeIf { it.isAttached }?.let { surface.localBoundingBoxOf(it) }
}

internal data class GradientElement(
    val palette: Palette,
    val look: Look,
    val shape: Shape,
    val enabled: Boolean,
    val interactionSource: InteractionSource?,
    val label: LabelPlace?,
) : ModifierNodeElement<GradientNode>() {
    override fun create() = GradientNode(palette, look, shape, enabled, interactionSource, label)

    override fun update(node: GradientNode) = node.update(palette, look, shape, enabled, interactionSource, label)

    override fun InspectorInfo.inspectableProperties() {
        name = "gradient"
        properties["palette"] = palette
        properties["look"] = look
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
    private var palette: Palette,
    private var look: Look,
    private var shape: Shape,
    private var enabled: Boolean,
    private var interactionSource: InteractionSource?,
    private var label: LabelPlace?,
) : Modifier.Node(), DrawModifierNode, PointerInputModifierNode, CompositionLocalConsumerModifierNode {
    private val stage = Stage()
    private var painter = painterOf(look)
    private var isLaidOut = false

    private val vividness = Spring(speed = 12f, damping = 1f, initial = if (enabled) 1f else 0f)
    private val paletteChange = Spring(speed = 9f, damping = 1f, initial = 1f)
    private val previousRamp = Ramp()
    private var rampIsCurrent = false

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
        stage.hover.snap(0f)
        stage.press.snap(0f)
        stage.focus.snap(0f)
    }

    fun update(
        palette: Palette,
        look: Look,
        shape: Shape,
        enabled: Boolean,
        interactionSource: InteractionSource?,
        label: LabelPlace?,
    ) {
        if (palette != this.palette) {
            previousRamp.copyFrom(stage.ramp)
            this.palette = palette
            paletteChange.snap(0f)
            paletteChange.target = 1f
        }
        if (look != this.look) {
            this.look = look
            painter = painterOf(look)
            isLaidOut = false
        }
        if (shape != this.shape) {
            this.shape = shape
            isLaidOut = false
        }
        if (enabled != this.enabled) {
            this.enabled = enabled
            vividness.target = if (enabled) 1f else 0f
            if (!enabled) stage.hover.target = 0f
        }
        this.label = label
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
                        stage.focus.target = if (byKeyboard && !isPointerDown) 1f else 0f
                    }
                    is FocusInteraction.Unfocus -> stage.focus.target = 0f
                }
                wake()
            }
        }
    }

    private fun press(position: Offset) {
        hasPress = true
        stage.press.target = 1f
        stage.pressAt(if (position.isSpecified) position else stage.size.toRect().center)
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
                stage.pointTo(change.position)
                if (!isTouch || change.pressed) stage.hover.target = 1f
            }
            PointerEventType.Press -> {
                isPointerDown = true
                stage.pointTo(change.position)
                stage.hover.target = 1f
                if (interactionSource == null) press(change.position)
            }
            PointerEventType.Release -> {
                isPointerDown = false
                if (isTouch) stage.hover.target = 0f
                if (interactionSource == null) release()
            }
            PointerEventType.Exit -> stage.hover.target = 0f
        }
        wake()
    }

    override fun onCancelPointerInput() {
        isPointerDown = false
        stage.hover.target = 0f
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
                stage.still = scale == 0f || systemReducesMotion()
                val now = withFrameNanos { now ->
                    val seconds = min((now - last) / 1e9f, LONGEST_FRAME) / if (scale > 0f) scale else 1f
                    step(seconds)
                    invalidateDraw()
                    now
                }
                last = now
                if (isBusy()) continue
                if (!isVisible || stage.still || !enabled) break
                nudges.tryReceive()
                // Drifting is slow enough for half the frames.
                withTimeoutOrNull(RESTING_FRAME) { nudges.receive() }
            }
        }
    }

    private fun isBusy() = stage.isMoving || vividness.isMoving || paletteChange.isMoving

    private fun step(seconds: Float) {
        if (!hasPress && stage.sincePress > SHORTEST_PRESS) stage.press.target = 0f
        stage.step(seconds)
        for (spring in arrayOf(vividness, paletteChange)) {
            if (spring.isMoving) rampIsCurrent = false
            if (stage.still) spring.snap() else spring.step(seconds)
        }
        val drift = if (stage.still) 0f else seconds * vividness.value
        stage.time += drift
        if (isLaidOut) painter.step(stage, if (stage.still) 0f else seconds)
    }

    override fun ContentDrawScope.draw() {
        if (size.isEmpty()) return drawContent()
        prepare()
        val shrink = 1f - stage.press.value * min(PRESS_DEPTH, stage.dp(5f) / max(size.width, size.height))
        val opacity = lerp(DISABLED_OPACITY, 1f, vividness.value.coerceIn(0f, 1f))
        withTransform({ if (interactionSource != null) scale(shrink, shrink) }) {
            if (opacity < 1f) {
                fading.alpha = opacity
                drawIntoCanvas { it.saveLayer(size.toRect().inflate(stage.dp(1f)), fading) }
            }
            with(painter) { paint(stage) }
            this@draw.drawContent()
            if (opacity < 1f) drawIntoCanvas { it.restore() }
            drawFocus(stage, palette.focusColor)
        }
    }

    private fun ContentDrawScope.prepare() {
        val labelBounds = label?.boundsIn(requireLayoutCoordinates())
        val changed = !isLaidOut || stage.size != size || stage.density.density != density ||
            stage.label != labelBounds
        if (!rampIsCurrent) {
            stage.ramp.mix(previousRamp, palette.ramp, paletteChange.value.coerceIn(0f, 1f), vividness.value)
            rampIsCurrent = true
        }
        if (!changed) return
        stage.label = labelBounds
        // The draw scope has its density only while it draws.
        stage.resize(size, shape, Density(density, fontScale), layoutDirection)
        painter.resize(stage)
        painter.step(stage, 0f)
        isLaidOut = true
    }

    private companion object {
        const val LONGEST_FRAME = 1f / 20f
        const val RESTING_FRAME = 24L
        const val SHORTEST_PRESS = 0.09f
        const val PRESS_DEPTH = 0.04f
        const val DISABLED_OPACITY = 0.5f
    }
}

private fun painterOf(look: Look): Painter = when (look) {
    Look.Flow -> FlowPainter()
    Look.Dots -> DotsPainter()
    Look.Edge -> EdgePainter()
}
