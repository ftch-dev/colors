package dev.ftch.colors

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * The palette as a halftone: a grid of small squares on a dark surface, larger where light falls on them.
 *
 * Every square hangs on a spring of its own, so the grid parts around the pointer and joins again behind it.
 * It always leaves room for the label.
 */
internal class DotsPainter : Painter {
    private var pitch = 1f
    private var unit = 1f
    private var count = 0
    private lateinit var homeX: FloatArray
    private lateinit var homeY: FloatArray
    private lateinit var shiftX: FloatArray
    private lateinit var shiftY: FloatArray
    private lateinit var speedX: FloatArray
    private lateinit var speedY: FloatArray

    /** How large a square may get before it touches the border. */
    private lateinit var room: FloatArray

    /** Where each square is in its own slow twinkling. */
    private lateinit var phases: FloatArray
    private lateinit var sides: FloatArray
    private lateinit var tones: FloatArray
    private lateinit var rim: Outline

    override fun resize(stage: Stage) {
        val size = stage.size
        // On whole pixels all squares have the same edges, so the grid has no moiré.
        pitch = max(2f, round(gridStep(size, wished = stage.dp(4f), most = 4000)))
        unit = unitOf(stage)
        val columns = floor((size.width - pitch * 0.4f) / pitch).toInt().coerceAtLeast(1)
        val rows = floor((size.height - pitch * 0.4f) / pitch).toInt().coerceAtLeast(1)
        val left = round((size.width - (columns - 1) * pitch) / 2)
        val top = round((size.height - (rows - 1) * pitch) / 2)
        val random = Random(11)
        count = columns * rows
        homeX = FloatArray(count) { left + it % columns * pitch }
        homeY = FloatArray(count) { top + it / columns * pitch }
        shiftX = FloatArray(count)
        shiftY = FloatArray(count)
        speedX = FloatArray(count)
        speedY = FloatArray(count)
        sides = FloatArray(count)
        tones = FloatArray(count)
        phases = FloatArray(count) { random.nextFloat() }
        room = FloatArray(count) {
            stage.contour.measure(homeX[it], homeY[it])
            2f * (stage.contour.depth - stage.dp(1.5f))
        }
        rim = stage.outlineInside(stage.dp(1f) / 2)
    }

    override fun step(stage: Stage, seconds: Float) {
        val pointer = stage.pointer
        val hover = stage.hover.value
        val press = stage.press.value
        // The pointer pushes the squares away, a press pulls them in.
        val push = stage.dp(8f) * hover * (1f - 1.6f * press)
        val reach = stage.dp(30f)
        val glow = stage.dp(56f)
        val ring = Ring(stage, speed = 260f, width = 20f, fading = 2.8f)
        val largest = pitch * 0.88f
        for (index in 0 until count) {
            val homeX = homeX[index]
            val homeY = homeY[index]
            val awayX = homeX - pointer.x
            val awayY = homeY - pointer.y
            val squared = awayX * awayX + awayY * awayY
            val near = falloff(squared, reach)
            if (seconds > 0f) {
                // The border holds the squares next to it, so none of them leaves the surface.
                val most = ((room[index] - pitch) / stage.dp(14f)).coerceIn(0f, 1f)
                val part = push * most * sqrt(near / max(squared, 0.01f))
                swing(index, awayX * part, awayY * part, seconds)
            }
            val x = homeX + shiftX[index]
            val y = homeY + shiftY[index]
            tones[index] = fold(silk(homeX / unit, homeY / unit, homeX / stage.size.width, stage.time))

            val slant = 1.05f * homeX / unit - 1.6f * homeY / unit
            var light = 0.66f + 0.34f * wave(slant + 0.4f * stage.time)
            light += (1f - light) * 0.7f * hover * falloff(squared, glow)
            light += 0.08f * wave(TURN * phases[index] + stage.time * (0.7f + phases[index]))
            light += (1f - light) * ring.at(homeX, homeY)
            light *= 1f - 0.6f * near * hover * (1f - press.coerceIn(0f, 1f))
            val side = largest * (light * roomForLabel(stage, x, y, hover)).coerceIn(0f, 1f)
            sides[index] = min(side, room[index])
        }
    }

    private fun swing(index: Int, targetX: Float, targetY: Float, seconds: Float) {
        val slice = seconds / 4
        repeat(4) {
            speedX[index] += ((targetX - shiftX[index]) * 280f - speedX[index] * 14f) * slice
            speedY[index] += ((targetY - shiftY[index]) * 280f - speedY[index] * 14f) * slice
            shiftX[index] += speedX[index] * slice
            shiftY[index] += speedY[index] * slice
        }
    }

    /** 0 on the label and 1 far from it, along an ellipse. The field comes closer when it is [hovered]. */
    private fun roomForLabel(stage: Stage, x: Float, y: Float, hovered: Float): Float {
        val label = stage.label ?: return 1f
        val besideX = max(0f, max(label.left - x, x - label.right))
        val besideY = max(0f, max(label.top - y, y - label.bottom))
        val beside = smooth((sqrt(besideX * besideX + besideY * besideY) - pitch * 0.5f) / stage.dp(5f))
        if (beside == 0f) return 0f

        val awayX = x - label.center.x
        val awayY = y - label.center.y
        val acrossX = awayX / (label.width / 2 + stage.dp(3f))
        val acrossY = awayY / (label.height / 2 + stage.dp(3f))
        val across = sqrt(acrossX * acrossX + acrossY * acrossY)
        val beyond = sqrt(awayX * awayX + awayY * awayY) * (1f - 1f / max(across, 1f))
        // A button that is hardly wider than its label still gets a full column at its ends.
        val free = max(1f, min(label.left, stage.size.width - label.right))
        val fade = min(stage.dp(lerp(24f, 14f, hovered)), free * lerp(0.55f, 0.4f, hovered))
        return beside * smooth(beyond / fade)
    }

    override fun DrawScope.paint(stage: Stage) {
        drawOutline(stage.outline, Ink)
        for (index in 0 until count) {
            val side = sides[index]
            if (side < 0.4f) continue
            drawRoundRect(
                color = Color(stage.ramp.argbAt(tones[index])),
                topLeft = Offset(homeX[index] + shiftX[index] - side / 2, homeY[index] + shiftY[index] - side / 2),
                size = Size(side, side),
                cornerRadius = CornerRadius(side * 0.25f),
            )
        }
        drawOutline(rim, Color.White.copy(alpha = 0.12f), style = Stroke(stage.dp(1f)))
    }
}
