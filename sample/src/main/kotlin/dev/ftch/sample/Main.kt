package dev.ftch.sample

import androidx.compose.ui.graphics.toPainter
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.singleWindowApplication
import javax.imageio.ImageIO

fun main() = singleWindowApplication(
    state = WindowState(size = DpSize(640.dp, 480.dp)),
    title = "Colors",
    icon = ImageIO.read(ClassLoader.getSystemResource("icon.png")).toPainter(),
) {
    App()
}
