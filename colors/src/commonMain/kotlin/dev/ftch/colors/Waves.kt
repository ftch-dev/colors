package dev.ftch.colors

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sqrt

internal const val TURN: Float = (2 * PI).toFloat()

/** A sine that is good to a thousandth and several times faster than the exact one. */
internal fun wave(angle: Float): Float {
    val turns = angle / TURN
    val part = (turns - floor(turns + 0.5f)) * 2f
    val rough = 4f * part * (1f - abs(part))
    return rough * (0.775f + 0.225f * abs(rough))
}

/** Runs from 0 to 1 and back again as [value] grows, and lingers at both ends. */
internal fun fold(value: Float): Float = 0.5f - 0.5f * wave((value + 0.5f) * PI.toFloat())

/** From 0 to 1 without a kink at either end. */
internal fun smooth(value: Float): Float {
    val part = value.coerceIn(0f, 1f)
    return part * part * (3f - 2f * part)
}

/** A soft hill: 1 in the middle, 0 from [reach] on, without a kink at either end. */
internal fun falloff(squaredDistance: Float, reach: Float): Float {
    val part = squaredDistance / (reach * reach)
    if (part >= 1f) return 0f
    val rest = 1f - part
    return rest * rest * rest
}

internal fun lerp(from: Float, to: Float, fraction: Float): Float = from + (to - from) * fraction

/**
 * Which part of the palette a point shows, as a number to [fold].
 *
 * It runs along the surface from the deep end of the palette to the light one, and slow waves bend it. [x] and
 * [y] are in multiples of [unitOf], so that a button and a card get folds that suit them.
 */
internal fun silk(x: Float, y: Float, along: Float, time: Float): Float {
    val bentX = x + 0.3f * wave(1.7f * y + 0.23f * time + 0.6f)
    val bentY = y + 0.4f * wave(0.9f * x - 0.19f * time)
    return 0.1f + 0.66f * along +
        0.17f * wave(1.2f * bentX + 1.5f * bentY + 0.31f * time) +
        0.12f * wave(-0.8f * bentX + 2.2f * bentY - 0.24f * time + 2.1f) +
        0.05f * wave(2.3f * bentX + 1.1f * bentY + 0.37f * time + 4.2f)
}

/** The length in pixels that [silk] counts in. */
internal fun unitOf(stage: Stage): Float =
    min(stage.size.width, stage.size.height).coerceIn(stage.dp(64f), stage.dp(200f))

/** The ring that runs outwards from where a surface was pressed. */
internal class Ring(stage: Stage, speed: Float, width: Float, fading: Float) {
    private val centerX = stage.pressedAt.x
    private val centerY = stage.pressedAt.y
    private val radius = stage.dp(speed) * min(stage.sincePress, 10f)
    private val width = stage.dp(width)
    private val strength = exp(-min(stage.sincePress, 10f) * fading)

    fun at(x: Float, y: Float): Float {
        if (strength < 0.01f) return 0f
        val offRing = sqrt((x - centerX) * (x - centerX) + (y - centerY) * (y - centerY)) - radius
        return strength * falloff(offRing * offRing, width)
    }
}
