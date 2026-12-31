package dev.ftch.colors

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Shader.TileMode
import androidx.compose.ui.graphics.Shader

internal actual class Texture actual constructor(actual val width: Int, actual val height: Int) {
    actual val pixels = IntArray(width * height)

    // The render thread may still read the last one while the next one is written.
    private val bitmaps = Array(3) { Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888) }
    private val matrix = Matrix()
    private var next = 0

    actual fun shader(scale: Float): Shader {
        val bitmap = bitmaps[next]
        next = (next + 1) % bitmaps.size
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        matrix.setTranslate(-0.5f, -0.5f)
        matrix.postScale(scale, scale)
        return BitmapShader(bitmap, TileMode.CLAMP, TileMode.CLAMP).apply { setLocalMatrix(matrix) }
    }
}

internal actual fun tilesOf(pixels: IntArray, side: Int): Shader =
    BitmapShader(Bitmap.createBitmap(pixels, side, side, Bitmap.Config.ARGB_8888), TileMode.REPEAT, TileMode.REPEAT)

// "Remove animations" reaches Compose as a MotionDurationScale of 0.
internal actual fun systemReducesMotion(): Boolean = false
