package dev.ftch.colors

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.sqrt

/** Draws one [Look]. It keeps its own state between frames and never touches the snapshot system. */
internal interface Painter {
    /** The surface has a new size, shape or density. */
    fun resize(stage: Stage)

    /** Time goes on by [seconds], which is 0 for a surface that holds still. */
    fun step(stage: Stage, seconds: Float)

    fun DrawScope.paint(stage: Stage)
}

/** Everything a [Painter] knows about its surface: size, shape, colors, and what the pointer does. */
internal class Stage {
    var size = Size.Zero
        private set
    var density: Density = Density(1f)
        private set
    lateinit var outline: Outline
        private set
    lateinit var contour: Contour
        private set
    lateinit var shape: Shape
        private set
    private var direction = LayoutDirection.Ltr

    /** Seconds on the surface's own clock, which stands still while nobody can see it. */
    var time = 0f

    /** No drifting and no swinging, only the colors answer. */
    var still = false

    val ramp = Ramp()

    /** Where the label is, for looks that keep the space behind it quiet. */
    var label: Rect? = null

    val hover = Spring(speed = 14f, damping = 1f)
    val press = Spring(speed = 30f, damping = 0.62f)
    val focus = Spring(speed = 26f, damping = 0.8f)

    private val pointerX = Spring(speed = 26f, damping = 0.9f)
    private val pointerY = Spring(speed = 26f, damping = 0.9f)

    /** The pointer, a little behind the real one as if it had weight. */
    val pointer: Offset get() = Offset(pointerX.value, pointerY.value)

    /** Pixels per second. */
    val pointerSpeed: Offset get() = Offset(pointerX.velocity, pointerY.velocity)

    /** Where the surface was pressed last. */
    var pressedAt = Offset.Zero
        private set

    /** Seconds since then. */
    var sincePress = Float.MAX_VALUE
        private set

    val isMoving: Boolean
        get() = hover.isMoving || press.isMoving || focus.isMoving || pointerX.isMoving || pointerY.isMoving ||
            sincePress < WAVE_SECONDS

    fun dp(value: Float): Float = value * density.density

    fun resize(size: Size, shape: Shape, density: Density, direction: LayoutDirection) {
        this.size = size
        this.shape = shape
        this.density = density
        this.direction = direction
        outline = shape.createOutline(size, direction, density)
        contour = Contour(outline)
    }

    fun outlineInside(inset: Float): Outline = shape.outlineInside(inset, size, direction, density)

    fun pointTo(position: Offset) {
        // A pointer that has just arrived doesn't fly in from where the last one left.
        val arrives = hover.value < 0.05f
        if (arrives || still) {
            pointerX.snap(position.x)
            pointerY.snap(position.y)
        } else {
            pointerX.target = position.x
            pointerY.target = position.y
        }
    }

    fun pressAt(position: Offset) {
        pressedAt = position
        sincePress = if (still) Float.MAX_VALUE else 0f
    }

    fun step(seconds: Float) {
        for (spring in arrayOf(hover, press, focus, pointerX, pointerY)) {
            if (still) spring.snap() else spring.step(seconds)
        }
        if (sincePress < WAVE_SECONDS) sincePress += seconds else sincePress = Float.MAX_VALUE
    }

    /** From 1 at the pointer to 0 at [reach] pixels away from it. */
    fun nearPointer(x: Float, y: Float, reach: Float): Float {
        val awayX = x - pointerX.value
        val awayY = y - pointerY.value
        return falloff(awayX * awayX + awayY * awayY, reach)
    }

    private companion object {
        const val WAVE_SECONDS = 1.4f
    }
}

/** Pixels between two points of a grid that covers [size] with at most [most] points. */
internal fun gridStep(size: Size, wished: Float, most: Int): Float {
    val points = (size.width / wished) * (size.height / wished)
    return if (points <= most) wished else wished * sqrt(points / most)
}
