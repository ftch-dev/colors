import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import dev.ftch.colors.GradientButton
import dev.ftch.colors.Look
import dev.ftch.colors.Palette
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ImageInfo
import java.io.File
import kotlin.math.roundToInt

private const val WIDTH = 480
private const val HEIGHT = 270
private const val SCALE = 4f
private const val SECONDS = 6f

private class Stop(val second: Float, val x: Float, val y: Float)

/** A hand on a mouse: it comes in, looks around, presses, and leaves. */
private val path = listOf(
    Stop(0.5f, 420f, 300f),
    Stop(1.4f, 326f, 142f),
    Stop(1.6f, 322f, 140f),
    Stop(2.7f, 152f, 128f),
    Stop(3.3f, 196f, 146f),
    Stop(3.6f, 200f, 145f),
    Stop(4.2f, 203f, 144f),
    Stop(5.1f, 60f, 300f),
)
private const val PRESSED_FROM = 3.6f
private const val PRESSED_TO = 3.95f

private fun handAt(second: Float): Offset {
    val next = path.indexOfFirst { it.second > second }
    if (next == 0) return Offset(path.first().x, path.first().y)
    if (next == -1) return Offset(path.last().x, path.last().y)
    val from = path[next - 1]
    val to = path[next]
    val part = (second - from.second) / (to.second - from.second)
    val eased = part * part * part * (part * (part * 6 - 15) + 10)
    return lerp(Offset(from.x, from.y), Offset(to.x, to.y), eased)
}

/** Six seconds of a pointer that visits the button, 60 frames each. Needs ffmpeg. */
fun video(look: Look, palette: Palette, file: File, ffmpeg: List<String>, stills: Map<Float, File> = emptyMap()) {
    var hand by mutableStateOf(Offset(-50f, -50f))
    var isDown by mutableStateOf(false)
    file.parentFile.mkdirs()
    val command = ffmpeg + listOf(
        "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "bgra",
        "-s", "${(WIDTH * SCALE).toInt()}x${(HEIGHT * SCALE).toInt()}", "-r", "60", "-i", "-",
        "-vf", "scale=out_color_matrix=bt709:out_range=tv", "-c:v", "libx264", "-preset", "slow", "-crf", "14",
        "-pix_fmt", "yuv420p", "-colorspace", "bt709", "-color_primaries", "bt709", "-color_trc", "bt709",
        "-movflags", "+faststart", file.path,
    )
    val encoder = ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.INHERIT).start()
    val film = Film(WIDTH, HEIGHT, SCALE) {
        Box(
            Modifier.fillMaxSize().background(Color.Black).drawWithContent {
                drawContent()
                drawCursor(hand * density, if (isDown) 1f else 0f)
            },
            contentAlignment = Alignment.Center,
        ) {
            GradientButton({}, Modifier.size(240.dp, 44.dp), palette = palette, look = look) {
                Text("Continue", style = TextStyle(fontFamily = Geist))
            }
        }
    }
    val bitmap = Bitmap().apply {
        allocPixels(ImageInfo((WIDTH * SCALE).toInt(), (HEIGHT * SCALE).toInt(), ColorType.BGRA_8888, ColorAlphaType.PREMUL))
    }
    film.use {
        it.run(2f).close()
        encoder.outputStream.use { stream ->
            for (index in 0 until (SECONDS * 60).toInt()) {
                val second = index / 60f
                hand = handAt(second)
                if (second > path.first().second) it.point(hand.x, hand.y)
                if (!isDown && second in PRESSED_FROM..PRESSED_TO) {
                    isDown = true
                    it.press(hand.x, hand.y)
                } else if (isDown && second > PRESSED_TO) {
                    isDown = false
                    it.release(hand.x, hand.y)
                }
                it.frame().use { image ->
                    image.readPixels(bitmap, 0, 0)
                    stream.write(bitmap.readPixels()!!)
                    stills.entries.firstOrNull { still -> (still.key * 60).roundToInt() == index }?.let { still -> image.save(still.value) }
                }
            }
        }
    }
    check(encoder.waitFor() == 0) { "ffmpeg failed for $file" }
}
