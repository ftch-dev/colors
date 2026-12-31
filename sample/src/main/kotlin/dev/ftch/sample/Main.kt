package dev.ftch.sample

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.singleWindowApplication

fun main() = singleWindowApplication(
    state = WindowState(size = DpSize(720.dp, 480.dp)),
    title = "Playground",
) {
    App()
}
