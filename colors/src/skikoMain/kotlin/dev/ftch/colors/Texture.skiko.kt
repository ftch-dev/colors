package dev.ftch.colors

import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.asComposeShader
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorSpace
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Matrix33
import org.jetbrains.skia.SamplingMode

internal actual class Texture actual constructor(actual val width: Int, actual val height: Int) {
    actual val pixels = IntArray(width * height)
    private val bytes = ByteArray(pixels.size * 4)

    actual fun shader(scale: Float): Shader {
        val offset = -0.5f * scale
        val matrix = Matrix33(scale, 0f, offset, 0f, scale, offset, 0f, 0f, 1f)
        return imageOf(pixels, width, height, bytes).use { image ->
            image.makeShader(FilterTileMode.CLAMP, FilterTileMode.CLAMP, SamplingMode.LINEAR, matrix).asComposeShader()
        }
    }
}

internal actual fun tilesOf(pixels: IntArray, side: Int): Shader =
    imageOf(pixels, side, side, ByteArray(pixels.size * 4)).use { image ->
        image.makeShader(FilterTileMode.REPEAT, FilterTileMode.REPEAT, SamplingMode.DEFAULT, null).asComposeShader()
    }

private fun imageOf(pixels: IntArray, width: Int, height: Int, bytes: ByteArray): Image {
    for (index in pixels.indices) {
        val color = pixels[index]
        bytes[index * 4] = color.toByte()
        bytes[index * 4 + 1] = (color shr 8).toByte()
        bytes[index * 4 + 2] = (color shr 16).toByte()
        bytes[index * 4 + 3] = (color ushr 24).toByte()
    }
    val info = ImageInfo(width, height, ColorType.BGRA_8888, ColorAlphaType.UNPREMUL, ColorSpace.sRGB)
    return Image.makeRaster(info, bytes, width * 4)
}
