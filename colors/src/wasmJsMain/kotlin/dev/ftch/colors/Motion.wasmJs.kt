package dev.ftch.colors

@OptIn(ExperimentalWasmJsInterop::class)
private fun prefersReducedMotion(): Boolean = js("window.matchMedia('(prefers-reduced-motion: reduce)').matches")

internal actual fun systemReducesMotion(): Boolean = prefersReducedMotion()
