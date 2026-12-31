package dev.ftch.colors.internal

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorSpace
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo

internal actual fun ImageBitmap.setPixels(argb: IntArray) {
    val bytes = ByteArray(argb.size * 4)
    argb.forEachIndexed { index, color ->
        bytes[index * 4] = color.toByte()
        bytes[index * 4 + 1] = (color shr 8).toByte()
        bytes[index * 4 + 2] = (color shr 16).toByte()
        bytes[index * 4 + 3] = (color shr 24).toByte()
    }
    val info = ImageInfo(width, height, ColorType.BGRA_8888, ColorAlphaType.OPAQUE, ColorSpace.sRGB)
    asSkiaBitmap().installPixels(info, bytes, width * 4)
}
