package dev.ftch.colors.internal

import androidx.compose.ui.graphics.ImageBitmap

/** Replaces all pixels with opaque ARGB colors, row by row. */
internal expect fun ImageBitmap.setPixels(argb: IntArray)

/** The system setting for less motion, where Compose doesn't apply it itself. */
internal expect fun isReduceMotionEnabled(): Boolean
