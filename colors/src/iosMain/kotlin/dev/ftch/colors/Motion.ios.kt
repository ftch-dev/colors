package dev.ftch.colors

import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

internal actual fun systemReducesMotion(): Boolean = UIAccessibilityIsReduceMotionEnabled()
