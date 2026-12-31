package dev.ftch.colors.internal

@OptIn(ExperimentalWasmJsInterop::class)
private fun prefersReducedMotion(): Boolean = js("window.matchMedia('(prefers-reduced-motion: reduce)').matches")

internal actual fun isReduceMotionEnabled(): Boolean = prefersReducedMotion()
