package dev.ftch.colors

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asSkiaPath
import androidx.compose.ui.graphics.skiaCanvas
import org.jetbrains.skia.ClipMode
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorSpace
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Rect
import org.jetbrains.skia.SamplingMode

// Uses no shader and no matrix: both changed in Compose 1.13, and the library has to run on older and newer versions.
internal actual class Texture actual constructor(
    actual val width: Int,
    actual val height: Int,
    private val repeats: Boolean,
) {
    actual val pixels = IntArray(width * height)
    private val bytes = ByteArray(pixels.size * 4)
    private val info = ImageInfo(width, height, ColorType.BGRA_8888, ColorAlphaType.UNPREMUL, ColorSpace.sRGB)
    private val area = PathCache()
    private val free = PathCache()
    private var image: Image? = null
    private var scale = 1f

    actual fun update(scale: Float) {
        for (index in pixels.indices) {
            val color = pixels[index]
            bytes[index * 4] = color.toByte()
            bytes[index * 4 + 1] = (color shr 8).toByte()
            bytes[index * 4 + 2] = (color shr 16).toByte()
            bytes[index * 4 + 3] = (color ushr 24).toByte()
        }
        image?.close()
        image = Image.makeRaster(info, bytes, width * 4)
        this.scale = scale
    }

    actual fun draw(canvas: Canvas, outline: Outline, hole: Outline?) {
        val image = image ?: return
        val skia = canvas.skiaCanvas
        skia.save()
        skia.clipPath(area.pathOf(outline).asSkiaPath(), ClipMode.INTERSECT, true)
        if (hole != null) skia.clipPath(free.pathOf(hole).asSkiaPath(), ClipMode.DIFFERENCE, true)
        val source = Rect.makeWH(width.toFloat(), height.toFloat())
        if (repeats) {
            for (row in 0..(outline.bounds.bottom / height).toInt()) {
                for (column in 0..(outline.bounds.right / width).toInt()) {
                    val tile = source.offset(column * width.toFloat(), row * height.toFloat())
                    skia.drawImageRect(image, source, tile, SamplingMode.DEFAULT, null, true)
                }
            }
        } else {
            val start = -0.5f * scale
            val whole = Rect.makeXYWH(start, start, width * scale, height * scale)
            skia.drawImageRect(image, source, whole, SamplingMode.LINEAR, null, true)
        }
        skia.restore()
    }

    /** The path of the last outline, which is the same one for many frames. */
    private class PathCache {
        private var outline: Outline? = null
        private var path = Path()

        fun pathOf(outline: Outline): Path {
            if (outline !== this.outline) {
                this.outline = outline
                path = Path().apply { addOutline(outline) }
            }
            return path
        }
    }
}
