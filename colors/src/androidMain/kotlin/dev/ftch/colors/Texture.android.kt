package dev.ftch.colors

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Shader.TileMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline

internal actual class Texture actual constructor(
    actual val width: Int,
    actual val height: Int,
    private val repeats: Boolean,
) {
    actual val pixels = IntArray(width * height)

    // The render thread may still read the last one while the next one is written.
    private val bitmaps = arrayOfNulls<Bitmap>(if (repeats) 1 else 3)
    private val matrix = Matrix()
    private val paint = Paint()
    private var next = 0
    private var hole: Outline? = null
    private var ring = Path()

    actual fun update(scale: Float) {
        val bitmap = bitmaps[next]
            ?: Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmaps[next] = it }
        next = (next + 1) % bitmaps.size
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        val tiles = if (repeats) TileMode.REPEAT else TileMode.CLAMP
        paint.shader = BitmapShader(bitmap, tiles, tiles).apply {
            if (repeats) return@apply
            matrix.setTranslate(-0.5f, -0.5f)
            matrix.postScale(scale, scale)
            setLocalMatrix(matrix)
        }
    }

    actual fun draw(canvas: Canvas, outline: Outline, hole: Outline?) {
        if (hole == null) return canvas.drawOutline(outline, paint)
        if (hole !== this.hole) {
            this.hole = hole
            ring = Path().apply {
                fillType = PathFillType.EvenOdd
                addOutline(outline)
                addOutline(hole)
            }
        }
        canvas.drawPath(ring, paint)
    }
}

// "Remove animations" reaches Compose as a MotionDurationScale of 0.
internal actual fun systemReducesMotion(): Boolean = false
