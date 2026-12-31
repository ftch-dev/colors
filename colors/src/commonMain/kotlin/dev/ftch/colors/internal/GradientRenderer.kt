package dev.ftch.colors.internal

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** What changes from frame to frame. Positions are in pixels, times in seconds. */
internal class GradientFrame(
    val time: Float,
    val pointer: Offset,
    val pointerVelocity: Offset,
    val hover: Float,
    val press: Float,
    val rippleCenter: Offset,
    val rippleTime: Float,
)

/**
 * Calculates the gradient on a coarse grid and scales it up. That looks the same as a shader, and works on
 * every Android version.
 */
internal class GradientRenderer(private val size: Size, private val density: Float) {
    private val cell = 3 * density * max(1f, sqrt(size.width * size.height / (9 * density * density * MAX_CELLS)))
    private val columns = ceil(size.width / cell).toInt() + 1
    private val rows = ceil(size.height / cell).toInt() + 1
    private val pixels = IntArray(columns * rows)
    private val image = ImageBitmap(columns, rows)

    /** The size of the waves: small surfaces get narrow ones. */
    private val waveSize = size.minDimension.coerceIn(64 * density, 200 * density)

    fun DrawScope.draw(ramp: IntArray, frame: GradientFrame, colorFilter: ColorFilter) {
        for (row in 0 until rows) {
            for (column in 0 until columns) {
                val tone = toneAt(Offset(column * cell, row * cell), frame)
                pixels[row * columns + column] = ramp[(tone * ramp.lastIndex).toInt().coerceIn(0, ramp.lastIndex)]
            }
        }
        image.setPixels(pixels)
        // Half a pixel to the left and up, because colors belong to the middle of a pixel.
        scale(cell, pivot = Offset.Zero) {
            drawImage(image, topLeft = Offset(-0.5f, -0.5f), colorFilter = colorFilter)
        }
    }

    /** The place in the palette for a point of the surface, from 0 to 1. */
    private fun toneAt(point: Offset, frame: GradientFrame): Float {
        val fromPointer = (point - frame.pointer).getDistance()
        val drag = frame.pointerVelocity * (DRAG_SECONDS * frame.hover * falloff(fromPointer, 30 * density))
        val light = falloff(fromPointer, 72 * density)

        var tone = waves(point - drag, frame.time)
        tone += (1 - tone) * 0.45f * light * frame.hover
        tone -= tone * 0.6f * light * frame.press
        if (frame.rippleTime < RIPPLE_SECONDS) {
            val fromRing = (point - frame.rippleCenter).getDistance() - 280 * density * frame.rippleTime
            tone += (1 - tone) * 0.45f * exp(-3.2f * frame.rippleTime) * falloff(fromRing, 40 * density)
        }
        return tone
    }

    /** From the first color on the left to the last one on the right, bent by slow waves. */
    private fun waves(point: Offset, time: Float): Float {
        val x = point.x / waveSize
        val y = point.y / waveSize
        val bentX = x + 0.3f * sin(1.7f * y + 0.23f * time + 0.6f)
        val bentY = y + 0.4f * sin(0.9f * x - 0.19f * time)
        val position = 0.1f + 0.66f * point.x / size.width +
            0.17f * sin(1.2f * bentX + 1.5f * bentY + 0.31f * time) +
            0.12f * sin(-0.8f * bentX + 2.2f * bentY - 0.24f * time + 2.1f) +
            0.05f * sin(2.3f * bentX + 1.1f * bentY + 0.37f * time + 4.2f)
        return 0.5f - 0.5f * cos(position * PI.toFloat())
    }

    /** 1 at a distance of 0, and softly down to 0 at [reach]. */
    private fun falloff(distance: Float, reach: Float): Float {
        val rest = (1 - (distance / reach) * (distance / reach)).coerceAtLeast(0f)
        return rest * rest * rest
    }

    companion object {
        const val RIPPLE_SECONDS = 1.4f
        private const val DRAG_SECONDS = 0.12f
        private const val MAX_CELLS = 3000
    }
}
