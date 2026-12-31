package dev.ftch.colors

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Outline

/**
 * A small picture that is written anew for every frame and stretched smoothly over a surface.
 *
 * @param repeats whether it is laid like tiles instead of continuing its last pixels.
 */
internal expect class Texture(width: Int, height: Int, repeats: Boolean = false) {
    val width: Int
    val height: Int

    /** Row by row, `0xAARRGGBB`, not premultiplied. */
    val pixels: IntArray

    /** Takes over the [pixels]. The middle of the first one lies at 0, 0 and the next one [scale] further. */
    fun update(scale: Float)

    /** Fills [outline], or draws a line of [lineWidth] along it. */
    fun draw(canvas: Canvas, outline: Outline, lineWidth: Float = 0f)
}

/** Whether the system asks for less motion in a way that Compose doesn't know about. */
internal expect fun systemReducesMotion(): Boolean
