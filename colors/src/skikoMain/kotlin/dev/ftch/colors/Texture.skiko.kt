package dev.ftch.colors

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asSkiaPath
import androidx.compose.ui.graphics.skiaCanvas
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorSpace
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Matrix33
import org.jetbrains.skia.Paint
import org.jetbrains.skia.PaintMode
import org.jetbrains.skia.SamplingMode

// Draws with Skia itself, because Compose's own wrapper of a shader changes from version to version.
internal actual class Texture actual constructor(
    actual val width: Int,
    actual val height: Int,
    private val repeats: Boolean,
) {
    actual val pixels = IntArray(width * height)
    private val bytes = ByteArray(pixels.size * 4)
    private val info = ImageInfo(width, height, ColorType.BGRA_8888, ColorAlphaType.UNPREMUL, ColorSpace.sRGB)
    private val paint = Paint().apply { isAntiAlias = true }
    private var outline: Outline? = null
    private var path = Path()

    actual fun update(scale: Float) {
        for (index in pixels.indices) {
            val color = pixels[index]
            bytes[index * 4] = color.toByte()
            bytes[index * 4 + 1] = (color shr 8).toByte()
            bytes[index * 4 + 2] = (color shr 16).toByte()
            bytes[index * 4 + 3] = (color ushr 24).toByte()
        }
        val image = Image.makeRaster(info, bytes, width * 4)
        val shader = if (repeats) {
            image.makeShader(FilterTileMode.REPEAT, FilterTileMode.REPEAT, SamplingMode.DEFAULT, null)
        } else {
            val offset = -0.5f * scale
            val matrix = Matrix33(scale, 0f, offset, 0f, scale, offset, 0f, 0f, 1f)
            image.makeShader(FilterTileMode.CLAMP, FilterTileMode.CLAMP, SamplingMode.LINEAR, matrix)
        }
        paint.shader = shader
        // The paint keeps what it needs. Waiting for the garbage collector would pile up one picture per frame.
        shader.close()
        image.close()
    }

    actual fun draw(canvas: Canvas, outline: Outline, lineWidth: Float) {
        if (outline !== this.outline) {
            this.outline = outline
            path = Path().apply { addOutline(outline) }
        }
        paint.mode = if (lineWidth > 0f) PaintMode.STROKE else PaintMode.FILL
        paint.strokeWidth = lineWidth
        canvas.skiaCanvas.drawPath(path.asSkiaPath(), paint)
    }
}
