package dev.ftch.colors

import kotlin.math.abs

/** A value on a spring. [speed] says how fast it moves, [damping] below 1 lets it swing past its target. */
internal class Spring(private val speed: Float, private val damping: Float, initial: Float = 0f) {
    var value = initial
        private set
    var velocity = 0f
        private set
    var target = initial

    val isMoving: Boolean get() = abs(target - value) > 0.001f || abs(velocity) > 0.01f

    fun step(seconds: Float) {
        if (!isMoving) return snap()
        var left = seconds
        while (left > 0f) {
            val slice = minOf(left, MAX_SLICE)
            velocity += ((target - value) * speed * speed - 2f * damping * speed * velocity) * slice
            value += velocity * slice
            left -= slice
        }
    }

    fun snap(to: Float = target) {
        target = to
        value = to
        velocity = 0f
    }

    private companion object {
        const val MAX_SLICE = 1f / 240f
    }
}
