package dev.ftch.colors

import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/** A dark surface with the palette along its border. A light runs there slowly, and comes to the pointer. */
internal class EdgePainter : Painter {
    private var step = 1f
    private lateinit var border: Texture
    private lateinit var sheen: Texture
    private lateinit var places: FloatArray
    private lateinit var depths: FloatArray
    private lateinit var rim: Outline
    private val borderPaint = Paint().apply { style = PaintingStyle.Stroke }
    private val sheenPaint = Paint()
    private val grain by lazy(LazyThreadSafetyMode.NONE) { grainPaint(strength = 3) }

    override fun resize(stage: Stage) {
        val size = stage.size
        step = gridStep(size, wished = stage.dp(3f), most = 3600)
        val columns = ceil(size.width / step).toInt() + 1
        val rows = ceil(size.height / step).toInt() + 1
        border = Texture(columns, rows)
        sheen = Texture(columns, rows)
        places = FloatArray(columns * rows)
        depths = FloatArray(columns * rows)
        for (index in places.indices) {
            stage.contour.measure(index % columns * step, index / columns * step)
            places[index] = stage.contour.place
            depths[index] = max(0f, stage.contour.depth)
        }
        val line = stage.dp(1.5f)
        rim = stage.outlineInside(line / 2)
        borderPaint.strokeWidth = line
    }

    override fun step(stage: Stage, seconds: Float) {
        val columns = border.width
        val hover = stage.hover.value
        val press = stage.press.value.coerceIn(0f, 1f)
        val travel = stage.time * 0.04f
        stage.contour.measure(stage.pressedAt.x, stage.pressedAt.y)
        val pressedPlace = stage.contour.place
        val pulse = min(stage.sincePress, 10f) * 0.95f
        val pulseStrength = exp(-min(stage.sincePress, 10f) * 2f)
        for (index in places.indices) {
            val x = index % columns * step
            val y = index / columns * step
            val place = places[index]
            // Two lights run opposite each other, and both go out when the pointer brings its own.
            val running = 0.5f + 0.5f * wave(2f * TURN * (place - travel))
            val near = stage.nearPointer(x, y, stage.dp(110f))
            var light = lerp(0.26f + 0.64f * running * running, 0.3f + 0.7f * near, hover)
            if (pulseStrength > 0.01f) {
                val apart = abs(place - pressedPlace).let { min(it, 1f - it) }
                light += (1f - light) * pulseStrength * falloff((apart - pulse) * (apart - pulse), 0.16f)
            }
            light += (1f - light) * 0.35f * press
            var tone = fold(2f * place - 1.3f * travel)
            tone += (1f - tone) * 0.5f * hover * stage.nearPointer(x, y, stage.dp(48f))
            val color = stage.ramp.argbAt(tone) and 0xFFFFFF
            border.pixels[index] = color or (alphaOf(light) shl 24)
            val inwards = falloff(depths[index] * depths[index], stage.dp(26f))
            val shine = hover * inwards * stage.nearPointer(x, y, stage.dp(84f)) * (0.34f + 0.16f * press)
            sheen.pixels[index] = color or (alphaOf(shine) shl 24)
        }
        borderPaint.shader = border.shader(step)
        sheenPaint.shader = sheen.shader(step)
    }

    private fun alphaOf(share: Float) = (share.coerceIn(0f, 1f) * 255f + 0.5f).toInt()

    override fun DrawScope.paint(stage: Stage) {
        drawOutline(stage.outline, Ink)
        drawIntoCanvas { canvas ->
            if (stage.hover.value > 0.004f) {
                canvas.drawOutline(stage.outline, sheenPaint)
                canvas.drawOutline(stage.outline, grain)
            }
            canvas.drawOutline(rim, borderPaint)
        }
    }
}
