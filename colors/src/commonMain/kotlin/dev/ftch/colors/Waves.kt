package dev.ftch.colors

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor

private const val TURN = (2 * PI).toFloat()

/** A sine that is good to a thousandth and several times faster than the exact one. */
internal fun wave(angle: Float): Float {
    val turns = angle / TURN
    val part = (turns - floor(turns + 0.5f)) * 2f
    val rough = 4f * part * (1f - abs(part))
    return rough * (0.775f + 0.225f * abs(rough))
}

/** Runs from 0 to 1 and back again as [value] grows, and lingers at both ends. */
internal fun fold(value: Float): Float = 0.5f - 0.5f * wave((value + 0.5f) * PI.toFloat())

/** A soft hill: 1 in the middle, 0 from [reach] on, without a kink at either end. */
internal fun falloff(squaredDistance: Float, reach: Float): Float {
    val part = squaredDistance / (reach * reach)
    if (part >= 1f) return 0f
    val rest = 1f - part
    return rest * rest * rest
}

internal fun lerp(from: Float, to: Float, fraction: Float): Float = from + (to - from) * fraction
