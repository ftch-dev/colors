package dev.ftch.colors.internal

import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

internal actual fun isReduceMotionEnabled(): Boolean = UIAccessibilityIsReduceMotionEnabled()
