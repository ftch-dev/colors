import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File

/** Runs a composition without a window and with its own clock, so that every run gives the same pictures. */
@OptIn(ExperimentalCoroutinesApi::class, androidx.compose.ui.InternalComposeUiApi::class)
class Film(width: Int, height: Int, scale: Float, content: @Composable () -> Unit) : AutoCloseable {
    private val dispatcher = StandardTestDispatcher()

    init {
        // Compose has no clock of its own for delays. With the property set in the build file, this one counts.
        Dispatchers.setMain(dispatcher)
    }

    private val scene = ImageComposeScene(
        width = (width * scale).toInt(),
        height = (height * scale).toInt(),
        density = Density(scale),
        coroutineContext = dispatcher,
        content = content,
    )
    private val scale = scale
    private var nanos = 0L
    private var isDown = false

    /** Lets one frame of 60 a second go by and returns it. */
    fun frame(): Image {
        nanos += FRAME
        dispatcher.scheduler.advanceTimeBy(nanos / 1_000_000 - dispatcher.scheduler.currentTime)
        dispatcher.scheduler.runCurrent()
        val image = scene.render(nanos)
        dispatcher.scheduler.runCurrent()
        return image
    }

    fun run(seconds: Float): Image {
        var last = frame()
        repeat((seconds * 60).toInt() - 1) {
            last.close()
            last = frame()
        }
        return last
    }

    /** Moves the pointer, in dp. */
    fun point(x: Float, y: Float) = send(PointerEventType.Move, x, y)

    fun press(x: Float, y: Float) {
        isDown = true
        send(PointerEventType.Press, x, y)
    }

    fun release(x: Float, y: Float) {
        isDown = false
        send(PointerEventType.Release, x, y)
    }

    fun tab() {
        scene.sendKeyEvent(KeyEvent(Key.Tab, KeyEventType.KeyDown))
        scene.sendKeyEvent(KeyEvent(Key.Tab, KeyEventType.KeyUp))
    }

    private fun send(type: PointerEventType, x: Float, y: Float) {
        scene.sendPointerEvent(
            eventType = type,
            position = Offset(x * scale, y * scale),
            timeMillis = nanos / 1_000_000,
            type = PointerType.Mouse,
            button = if (type == PointerEventType.Move) null else PointerButton.Primary,
        )
    }

    override fun close() {
        scene.close()
        Dispatchers.resetMain()
    }

    private companion object {
        const val FRAME = 16_666_667L
    }
}

fun Image.save(file: File) {
    file.parentFile.mkdirs()
    file.writeBytes(encodeToData(EncodedImageFormat.PNG)!!.bytes)
}
