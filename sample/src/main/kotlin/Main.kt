import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.window.singleWindowApplication
import androidx.compose.ui.Alignment

fun main() = singleWindowApplication(
    state = androidx.compose.ui.window.WindowState(
        size = DpSize(720.dp, 480.dp),
        position = WindowPosition(Alignment.Center),
    ),
    title = "Playground",
) {
    App()
}
