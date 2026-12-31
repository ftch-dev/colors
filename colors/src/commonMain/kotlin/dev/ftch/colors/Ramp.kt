package dev.ftch.colors

import androidx.compose.ui.graphics.Color
import kotlin.math.cbrt
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

private const val STEPS = 512

/**
 * A palette as a table of ready colors, so that a frame only looks colors up.
 *
 * Everything that is drawn comes from this table. A color that is readable everywhere in it is readable
 * everywhere on the surface.
 */
internal class Ramp private constructor(private val lab: FloatArray, private val argb: IntArray) {

    /** A ramp to mix others into. */
    constructor() : this(FloatArray(STEPS * 3), IntArray(STEPS))

    fun argbAt(fraction: Float): Int = argb[(fraction * (STEPS - 1) + 0.5f).toInt().coerceIn(0, STEPS - 1)]

    /** Becomes the mixture of [from] and [to], with only [vividness] of its color left. */
    fun mix(from: Ramp, to: Ramp, fraction: Float, vividness: Float) {
        for (index in 0 until STEPS) {
            val at = index * 3
            val lightness = lerp(from.lab[at], to.lab[at], fraction)
            val greenRed = lerp(from.lab[at + 1], to.lab[at + 1], fraction) * vividness
            val blueYellow = lerp(from.lab[at + 2], to.lab[at + 2], fraction) * vividness
            lab[at] = lightness
            lab[at + 1] = greenRed
            lab[at + 2] = blueYellow
            argb[index] = oklabToArgb(lightness, greenRed, blueYellow)
        }
    }

    fun copyFrom(other: Ramp) {
        other.lab.copyInto(lab)
        other.argb.copyInto(argb)
    }

    /** The lowest contrast that [color] has with any color of this ramp. */
    fun leastContrastWith(color: Color): Float = argb.minOf { contrast(luminance(Color(it)), luminance(color)) }

    companion object {
        fun of(colors: List<Color>): Ramp {
            val stops = Array(3) { FloatArray(colors.size) }
            colors.forEachIndexed { index, color ->
                val lab = oklabOf(color)
                for (channel in 0..2) stops[channel][index] = lab[channel]
            }
            val slopes = Array(3) { slopesOf(stops[it]) }
            val lab = FloatArray(STEPS * 3)
            val argb = IntArray(STEPS)
            for (index in 0 until STEPS) {
                val position = index * (colors.size - 1) / (STEPS - 1f)
                val left = min(position.toInt(), colors.size - 2)
                for (channel in 0..2) {
                    lab[index * 3 + channel] = hermite(stops[channel], slopes[channel], left, position - left)
                }
                argb[index] = oklabToArgb(lab[index * 3], lab[index * 3 + 1], lab[index * 3 + 2])
            }
            return Ramp(lab, argb)
        }
    }
}

/** Slopes for a curve that goes through all [values] without a kink and never beyond them. */
private fun slopesOf(values: FloatArray): FloatArray {
    val steps = FloatArray(values.size - 1) { values[it + 1] - values[it] }
    return FloatArray(values.size) { index ->
        when (index) {
            0 -> steps.first()
            values.lastIndex -> steps.last()
            else -> {
                val before = steps[index - 1]
                val after = steps[index]
                if (before * after <= 0f) 0f else 2f * before * after / (before + after)
            }
        }
    }
}

private fun hermite(values: FloatArray, slopes: FloatArray, left: Int, t: Float): Float {
    val t2 = t * t
    val t3 = t2 * t
    return (2 * t3 - 3 * t2 + 1) * values[left] + (t3 - 2 * t2 + t) * slopes[left] +
        (3 * t2 - 2 * t3) * values[left + 1] + (t3 - t2) * slopes[left + 1]
}

/** Lightness, green to red, blue to yellow. https://bottosson.github.io/posts/oklab */
internal fun oklabOf(color: Color): FloatArray {
    val red = linear(color.red)
    val green = linear(color.green)
    val blue = linear(color.blue)
    val long = cbrt(0.4122214708f * red + 0.5363325363f * green + 0.0514459929f * blue)
    val medium = cbrt(0.2119034982f * red + 0.6806995451f * green + 0.1073969566f * blue)
    val short = cbrt(0.0883024619f * red + 0.2817188376f * green + 0.6299787005f * blue)
    return floatArrayOf(
        0.2104542553f * long + 0.7936177850f * medium - 0.0040720468f * short,
        1.9779984951f * long - 2.4285922050f * medium + 0.4505937099f * short,
        0.0259040371f * long + 0.7827717662f * medium - 0.8086757660f * short,
    )
}

internal fun oklabToArgb(lightness: Float, greenRed: Float, blueYellow: Float): Int {
    val long = lightness + 0.3963377774f * greenRed + 0.2158037573f * blueYellow
    val medium = lightness - 0.1055613458f * greenRed - 0.0638541728f * blueYellow
    val short = lightness - 0.0894841775f * greenRed - 1.2914855480f * blueYellow
    val long3 = long * long * long
    val medium3 = medium * medium * medium
    val short3 = short * short * short
    val red = channel(4.0767416621f * long3 - 3.3077115913f * medium3 + 0.2309699292f * short3)
    val green = channel(-1.2684380046f * long3 + 2.6097574011f * medium3 - 0.3413193965f * short3)
    val blue = channel(-0.0041960863f * long3 - 0.7034186147f * medium3 + 1.7076147010f * short3)
    return (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
}

private fun linear(channel: Float): Float =
    if (channel <= 0.04045f) channel / 12.92f else ((channel + 0.055f) / 1.055f).pow(2.4f)

private fun channel(linear: Float): Int {
    val value = linear.coerceIn(0f, 1f)
    val encoded = if (value <= 0.0031308f) value * 12.92f else 1.055f * value.pow(1 / 2.4f) - 0.055f
    return (encoded * 255f + 0.5f).toInt()
}

internal fun luminance(color: Color): Float =
    0.2126f * linear(color.red) + 0.7152f * linear(color.green) + 0.0722f * linear(color.blue)

internal fun contrast(one: Float, other: Float): Float = (max(one, other) + 0.05f) / (min(one, other) + 0.05f)

internal fun chromaOf(color: Color): Float = oklabOf(color).let { sqrt(it[1] * it[1] + it[2] * it[2]) }
