package dev.ftch.colors

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

internal const val DENSITY = 2f

/** A composition without a window that runs on its own clock. All positions are in dp. */
@OptIn(ExperimentalCoroutinesApi::class, InternalComposeUiApi::class)
internal class Scene(
    private val width: Int,
    private val height: Int,
    context: CoroutineContext = EmptyCoroutineContext,
    content: @Composable () -> Unit,
) : AutoCloseable {
    private val dispatcher = StandardTestDispatcher()

    init {
        // Compose has no clock of its own for delays. With the property set in the build file, this one counts.
        Dispatchers.setMain(dispatcher)
    }

    private val scene = ImageComposeScene(
        width = (width * DENSITY).toInt(),
        height = (height * DENSITY).toInt(),
        density = Density(DENSITY),
        coroutineContext = dispatcher + context,
        content = content,
    )
    private var nanos = 0L

    /** Whether anything still asks for new frames. */
    val isBusy: Boolean get() = scene.hasInvalidations()

    /** Lets [seconds] go by, 60 frames each, and returns the last frame. */
    fun run(seconds: Float): Picture {
        repeat((seconds * 60).toInt() - 1) { frame().close() }
        return frame().use { Picture(Bitmap.makeFromImage(it)) }
    }

    private fun frame(): Image {
        nanos += 16_666_667
        dispatcher.scheduler.advanceTimeBy(nanos / 1_000_000 - dispatcher.scheduler.currentTime)
        dispatcher.scheduler.runCurrent()
        return scene.render(nanos).also { dispatcher.scheduler.runCurrent() }
    }

    fun send(type: PointerEventType, x: Float, y: Float) = scene.sendPointerEvent(
        eventType = type,
        position = Offset(x, y) * DENSITY,
        timeMillis = nanos / 1_000_000,
        button = PointerButton.Primary.takeIf { type != PointerEventType.Move },
    )

    fun key(key: Key) {
        scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyDown))
        scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyUp))
    }

    override fun close() {
        scene.close()
        Dispatchers.resetMain()
    }
}

internal class Picture(private val bitmap: Bitmap) {
    fun at(x: Float, y: Float): Color = Color(bitmap.getColor((x * DENSITY).toInt(), (y * DENSITY).toInt()))

    /** All pixels between the given edges, in dp. */
    fun area(left: Float, top: Float, right: Float, bottom: Float): List<Color> = buildList {
        for (y in (top * DENSITY).toInt() until (bottom * DENSITY).toInt()) {
            for (x in (left * DENSITY).toInt() until (right * DENSITY).toInt()) add(Color(bitmap.getColor(x, y)))
        }
    }

    fun sameAs(other: Picture): Boolean = bitmap.readPixels().contentEquals(other.bitmap.readPixels())
}
