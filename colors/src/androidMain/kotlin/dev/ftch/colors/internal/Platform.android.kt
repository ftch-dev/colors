package dev.ftch.colors.internal

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap

internal actual fun ImageBitmap.setPixels(argb: IntArray) =
    asAndroidBitmap().setPixels(argb, 0, width, 0, 0, width, height)

// Compose reads "Remove animations" itself, as a MotionDurationScale of 0.
internal actual fun isReduceMotionEnabled(): Boolean = false
