package dev.ftch.colors

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import kotlin.math.ceil

/**
 * The palette over the whole surface, bent like silk.
 *
 * Its colors are worked out for a coarse grid and stretched, which looks the same as a shader and works on
 * every version of Android. Each point of the grid hangs on a spring, and the pointer drags the points along.
 */
internal class FlowPainter : Painter {
    private var step = 1f
    private var unit = 1f
    private lateinit var texture: Texture
    private lateinit var shiftX: FloatArray
    private lateinit var shiftY: FloatArray
    private lateinit var speedX: FloatArray
    private lateinit var speedY: FloatArray
    private lateinit var rim: Outline
    private lateinit var rimBrush: Brush
    private val paint = Paint()
    private val grain by lazy(LazyThreadSafetyMode.NONE) { grainPaint(strength = 5) }

    override fun resize(stage: Stage) {
        val size = stage.size
        step = gridStep(size, wished = stage.dp(3f), most = 3600)
        unit = unitOf(stage)
        val columns = ceil(size.width / step).toInt() + 1
        val rows = ceil(size.height / step).toInt() + 1
        texture = Texture(columns, rows)
        shiftX = FloatArray(columns * rows)
        shiftY = FloatArray(columns * rows)
        speedX = FloatArray(columns * rows)
        speedY = FloatArray(columns * rows)
        val line = stage.dp(1f)
        rim = stage.outlineInside(line / 2)
        rimBrush = Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.42f),
            0.5f to Color.White.copy(alpha = 0.1f),
            1f to Color.Black.copy(alpha = 0.08f),
            endY = size.height,
        )
    }

    override fun step(stage: Stage, seconds: Float) {
        if (seconds > 0f) stir(stage, seconds)
        color(stage)
    }

    private fun stir(stage: Stage, seconds: Float) {
        val reach = stage.dp(30f)
        val pull = stage.pointerSpeed * (stage.hover.value * 9f)
        val columns = texture.width
        val rows = texture.height
        for (row in 0 until rows) {
            for (column in 0 until columns) {
                val index = row * columns + column
                val near = stage.nearPointer(column * step, row * step, reach)
                val left = if (column > 0) index - 1 else index
                val right = if (column < columns - 1) index + 1 else index
                val above = if (row > 0) index - columns else index
                val below = if (row < rows - 1) index + columns else index
                // Neighbors hold each other, so the cloth moves as one.
                val holdX = shiftX[left] + shiftX[right] + shiftX[above] + shiftX[below] - 4f * shiftX[index]
                val holdY = shiftY[left] + shiftY[right] + shiftY[above] + shiftY[below] - 4f * shiftY[index]
                speedX[index] += (pull.x * near + holdX * 60f - shiftX[index] * 14f - speedX[index] * 5f) * seconds
                speedY[index] += (pull.y * near + holdY * 60f - shiftY[index] * 14f - speedY[index] * 5f) * seconds
            }
        }
        for (index in shiftX.indices) {
            shiftX[index] += speedX[index] * seconds
            shiftY[index] += speedY[index] * seconds
        }
    }

    private fun color(stage: Stage) {
        val columns = texture.width
        val pixels = texture.pixels
        val hover = stage.hover.value
        val press = stage.press.value
        val ring = Ring(stage, speed = 280f, width = 40f, fading = 3.2f)
        for (row in 0 until texture.height) {
            for (column in 0 until columns) {
                val index = row * columns + column
                val atX = column * step
                val atY = row * step
                val x = atX - shiftX[index]
                val y = atY - shiftY[index]
                var tone = fold(silk(x / unit, y / unit, x / stage.size.width, stage.time))
                // Light gathers under the pointer, and a press pushes it down into the deep colors.
                val near = stage.nearPointer(atX, atY, stage.dp(72f))
                tone += (1f - tone) * 0.45f * near * hover
                tone -= tone * 0.6f * near * press.coerceIn(0f, 1f)
                tone += (1f - tone) * 0.45f * ring.at(atX, atY)
                pixels[index] = stage.ramp.argbAt(tone)
            }
        }
        paint.shader = texture.shader(step)
    }

    override fun DrawScope.paint(stage: Stage) {
        drawIntoCanvas { canvas ->
            canvas.drawOutline(stage.outline, paint)
            canvas.drawOutline(stage.outline, grain)
        }
        drawOutline(rim, rimBrush, style = Stroke(stage.dp(1f)))
    }
}
