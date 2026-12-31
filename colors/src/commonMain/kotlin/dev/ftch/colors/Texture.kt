package dev.ftch.colors

import androidx.compose.ui.graphics.Shader

/** A small picture that is written anew for every frame and stretched smoothly over a surface. */
internal expect class Texture(width: Int, height: Int) {
    val width: Int
    val height: Int

    /** Row by row, `0xAARRGGBB`, not premultiplied. */
    val pixels: IntArray

    /** The pixels as they are now. The middle of the first one lies at 0, 0 and the next one [scale] further. */
    fun shader(scale: Float): Shader
}

/** Repeats a square picture in its own size. */
internal expect fun tilesOf(pixels: IntArray, side: Int): Shader

/** Whether the system asks for less motion in a way that Compose doesn't know about. */
internal expect fun systemReducesMotion(): Boolean
