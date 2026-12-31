package dev.ftch.colors

import androidx.compose.ui.graphics.Paint
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

private const val SIDE = 128

/** Noise too fine to see as noise. It hides the steps between neighboring colors of a wide, slow gradient. */
internal fun grainPaint(strength: Int): Paint = Paint().apply { shader = tilesOf(grainPixels(strength), SIDE) }

private fun grainPixels(strength: Int): IntArray {
    val random = Random(7)
    val white = FloatArray(SIDE * SIDE) { random.nextFloat() - 0.5f }
    return IntArray(SIDE * SIDE) { index ->
        val column = index % SIDE
        val row = index / SIDE
        fun at(x: Int, y: Int) = white[(y + SIDE) % SIDE * SIDE + (x + SIDE) % SIDE]
        // Without its low frequencies the noise has no clouds.
        val around = at(column - 1, row) + at(column + 1, row) + at(column, row - 1) + at(column, row + 1)
        val value = white[index] - around / 4f
        val alpha = (abs(value) * 2f * strength).roundToInt().coerceAtMost(2 * strength)
        (alpha shl 24) or if (value > 0f) 0xFFFFFF else 0
    }
}
