package dev.ftch.colors

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * A palette over a whole surface, bent like silk. It keeps its own state between frames and never touches the
 * snapshot system.
 *
 * Its colors are worked out for a coarse grid and stretched, which looks the same as a shader and works on
 * every version of Android. Each point of the grid hangs on a spring, and the pointer drags the points along.
 */
internal class Silk(palette: Palette, isVivid: Boolean) {
    var palette = palette
        set(value) {
            mixColors()
            previous.copyFrom(ramp)
            field = value
            change.snap(0f)
            change.target = 1f
        }

    /** No drifting and no swinging, only the colors answer. */
    var still = false

    val hover = Spring(speed = 14f, damping = 1f)
    val press = Spring(speed = 30f, damping = 0.62f)
    val focus = Spring(speed = 26f, damping = 0.8f)

    /** 1 with all colors, 0 in gray. */
    val vividness = Spring(speed = 12f, damping = 1f, initial = if (isVivid) 1f else 0f)

    /** Seconds since the last press. */
    var sincePress = Float.MAX_VALUE
        private set

    val isMoving: Boolean get() = sincePress < RING_SECONDS || springs.any { it.isMoving }

    // The pointer, a little behind the real one as if it had weight.
    private val pointerX = Spring(speed = 26f, damping = 0.9f)
    private val pointerY = Spring(speed = 26f, damping = 0.9f)
    private var pressedAt = Offset.Zero

    /** From the previous palette to this one. */
    private val change = Spring(speed = 9f, damping = 1f, initial = 1f)
    private val springs = arrayOf(hover, press, focus, vividness, change, pointerX, pointerY)
    private val previous = Ramp()
    private val ramp = Ramp()
    private var rampIsCurrent = false

    private var time = 0f

    private var size = Size.Zero
    private var shape: Shape? = null
    private var direction = LayoutDirection.Ltr
    private var density = Density(1f)
    private lateinit var outline: Outline
    private lateinit var rim: Outline
    private lateinit var rimBrush: Brush

    private var texture: Texture? = null
    private val grain = grain()

    /** Pixels between two points of the grid. */
    private var pitch = 1f
    private var shiftX = FloatArray(0)
    private var shiftY = FloatArray(0)
    private var speedX = FloatArray(0)
    private var speedY = FloatArray(0)

    fun pointTo(position: Offset) {
        // A pointer that has just arrived doesn't fly in from where the last one left.
        if (still || hover.value < 0.05f) {
            pointerX.snap(position.x)
            pointerY.snap(position.y)
        } else {
            pointerX.target = position.x
            pointerY.target = position.y
        }
    }

    /** Sends a ring out from [position], or from the middle if there is none. */
    fun pressAt(position: Offset?) {
        pressedAt = position ?: Offset(size.width / 2, size.height / 2)
        sincePress = if (still) Float.MAX_VALUE else 0f
    }

    /** Time goes on by [seconds]. */
    fun step(seconds: Float) {
        if (vividness.isMoving || change.isMoving) rampIsCurrent = false
        for (spring in springs) if (still) spring.snap() else spring.step(seconds)
        if (sincePress < RING_SECONDS) sincePress += seconds else sincePress = Float.MAX_VALUE
        val texture = texture ?: return
        if (!still) {
            time += seconds * vividness.value
            stir(texture, seconds)
        }
        color(texture)
    }

    /** Takes on a size and a shape. Nothing happens if it already has them. */
    fun fit(size: Size, shape: Shape, density: Density, direction: LayoutDirection) {
        val isSameDensity = density.density == this.density.density && density.fontScale == this.density.fontScale
        if (isSameDensity && size == this.size && shape == this.shape && direction == this.direction) return
        this.size = size
        this.shape = shape
        this.direction = direction
        // A draw scope has its density only while it draws.
        this.density = Density(density.density, density.fontScale)

        outline = shape.createOutline(size, direction, this.density)
        rim = shape.outlineInside(dp(0.5f), size, direction, this.density)
        rimBrush = Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.42f),
            0.5f to Color.White.copy(alpha = 0.1f),
            1f to Color.Black.copy(alpha = 0.08f),
            endY = size.height,
        )

        val points = size.width / dp(3f) * (size.height / dp(3f))
        pitch = dp(3f) * max(1f, sqrt(points / MOST_POINTS))
        val columns = ceil(size.width / pitch).toInt() + 1
        val rows = ceil(size.height / pitch).toInt() + 1
        shiftX = FloatArray(columns * rows)
        shiftY = FloatArray(columns * rows)
        speedX = FloatArray(columns * rows)
        speedY = FloatArray(columns * rows)
        texture = Texture(columns, rows).also(::color)
    }

    /** The pointer drags the points along, and neighbors hold each other, so the cloth moves as one. */
    private fun stir(texture: Texture, seconds: Float) {
        val pullX = pointerX.velocity * hover.value * 9f
        val pullY = pointerY.velocity * hover.value * 9f
        val columns = texture.width
        val rows = texture.height
        for (row in 0 until rows) {
            for (column in 0 until columns) {
                val index = row * columns + column
                val near = nearPointer(column * pitch, row * pitch, reach = dp(30f))
                val left = if (column > 0) index - 1 else index
                val right = if (column < columns - 1) index + 1 else index
                val above = if (row > 0) index - columns else index
                val below = if (row < rows - 1) index + columns else index
                val holdX = shiftX[left] + shiftX[right] + shiftX[above] + shiftX[below] - 4f * shiftX[index]
                val holdY = shiftY[left] + shiftY[right] + shiftY[above] + shiftY[below] - 4f * shiftY[index]
                speedX[index] += (pullX * near + holdX * 60f - shiftX[index] * 14f - speedX[index] * 5f) * seconds
                speedY[index] += (pullY * near + holdY * 60f - shiftY[index] * 14f - speedY[index] * 5f) * seconds
            }
        }
        for (index in shiftX.indices) {
            shiftX[index] += speedX[index] * seconds
            shiftY[index] += speedY[index] * seconds
        }
    }

    private fun color(texture: Texture) {
        mixColors()
        val columns = texture.width
        // A button and a card get folds that suit them.
        val unit = min(size.width, size.height).coerceIn(dp(64f), dp(200f))
        val hovered = hover.value
        val pressed = press.value.coerceIn(0f, 1f)
        val glow = dp(72f)
        val hasRing = sincePress < RING_SECONDS
        val ringStrength = if (hasRing) 0.45f * exp(-3.2f * sincePress) else 0f
        val ringRadius = if (hasRing) dp(280f) * sincePress else 0f
        val ringWidth = dp(40f)
        for (index in texture.pixels.indices) {
            val atX = index % columns * pitch
            val atY = index / columns * pitch
            val x = atX - shiftX[index]
            val y = atY - shiftY[index]
            var tone = toneAt(x / unit, y / unit, x / size.width)
            // Light gathers under the pointer, and a press pushes it down into the deep colors.
            val near = nearPointer(atX, atY, glow)
            tone += (1f - tone) * 0.45f * near * hovered
            tone -= tone * 0.6f * near * pressed
            if (hasRing) {
                val awayX = atX - pressedAt.x
                val awayY = atY - pressedAt.y
                val offRing = sqrt(awayX * awayX + awayY * awayY) - ringRadius
                tone += (1f - tone) * ringStrength * falloff(offRing * offRing, ringWidth)
            }
            texture.pixels[index] = ramp.argbAt(tone)
        }
        texture.update(pitch)
    }

    /**
     * Which part of the palette a point shows, from 0 to 1. It runs along the surface from the deep end of the
     * palette to the light one, and slow waves bend it.
     */
    private fun toneAt(x: Float, y: Float, along: Float): Float {
        val bentX = x + 0.3f * wave(1.7f * y + 0.23f * time + 0.6f)
        val bentY = y + 0.4f * wave(0.9f * x - 0.19f * time)
        return fold(
            0.1f + 0.66f * along +
                0.17f * wave(1.2f * bentX + 1.5f * bentY + 0.31f * time) +
                0.12f * wave(-0.8f * bentX + 2.2f * bentY - 0.24f * time + 2.1f) +
                0.05f * wave(2.3f * bentX + 1.1f * bentY + 0.37f * time + 4.2f),
        )
    }

    private fun mixColors() {
        if (rampIsCurrent) return
        ramp.mix(previous, palette.ramp, change.value.coerceIn(0f, 1f), vividness.value.coerceIn(0f, 1f))
        rampIsCurrent = true
    }

    /** From 1 at the pointer to 0 at [reach] pixels away from it. */
    private fun nearPointer(x: Float, y: Float, reach: Float): Float {
        val awayX = x - pointerX.value
        val awayY = y - pointerY.value
        return falloff(awayX * awayX + awayY * awayY, reach)
    }

    fun DrawScope.drawSurface() {
        drawIntoCanvas { canvas ->
            texture?.draw(canvas, outline)
            grain.draw(canvas, outline)
        }
        drawOutline(rim, rimBrush, style = Stroke(this@Silk.dp(1f)))
    }

    /** A ring outside the surface, in a tone that stands out on black and on white. */
    fun DrawScope.drawFocus() {
        val focused = focus.value
        if (focused < 0.01f) return
        val line = this@Silk.dp(2f)
        val gap = this@Silk.dp(3f) * focused
        drawOutline(
            outline = shape!!.outlineInside(-gap, size, layoutDirection, this),
            color = palette.focusColor.copy(alpha = focused.coerceIn(0f, 1f)),
            style = Stroke(line),
        )
    }

    private fun dp(value: Float): Float = value * density.density

    private companion object {
        const val RING_SECONDS = 1.4f
        const val MOST_POINTS = 3600
    }
}
