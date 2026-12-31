package dev.ftch.colors

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

private const val SIDE = 128
private const val STRENGTH = 5

/** Noise too fine to see as noise. It hides the steps between neighboring colors of a wide, slow gradient. */
internal fun grain(): Texture = Texture(SIDE, SIDE, repeats = true).apply {
    val random = Random(7)
    val white = FloatArray(SIDE * SIDE) { random.nextFloat() - 0.5f }
    fun at(column: Int, row: Int) = white[(row + SIDE) % SIDE * SIDE + (column + SIDE) % SIDE]
    for (index in pixels.indices) {
        val column = index % SIDE
        val row = index / SIDE
        // Without its low frequencies the noise has no clouds.
        val around = at(column - 1, row) + at(column + 1, row) + at(column, row - 1) + at(column, row + 1)
        val value = white[index] - around / 4f
        val alpha = (abs(value) * 2f * STRENGTH).roundToInt()
        pixels[index] = (alpha shl 24) or if (value > 0f) 0xFFFFFF else 0
    }
    update(scale = 1f)
}
