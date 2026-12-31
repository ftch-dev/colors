import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.ftch.colors.GradientButton
import dev.ftch.colors.Palette
import org.jetbrains.skia.Image
import org.jetbrains.skia.Surface

private const val SCALE = 2f

enum class State { Rest, Hover, Pressed, Focused, Disabled }

private val Dark = Color.Black
private val Light = Color.White

/** One button in one state, with some of the page around it. */
private fun cell(palette: Palette, state: State, page: Color): Image {
    val width = 176
    val margin = 14
    // Beside the label, so that both can be seen.
    val pointerX = margin + width * 0.2f
    val pointerY = margin + 25f
    val hasPointer = state == State.Hover || state == State.Pressed
    val film = Film(width + 2 * margin, 44 + 2 * margin, SCALE) {
        Box(
            Modifier.fillMaxSize().background(page).drawWithContent {
                drawContent()
                if (hasPointer) {
                    drawCursor(Offset(pointerX, pointerY) * density, if (state == State.Pressed) 1f else 0f)
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            GradientButton({}, Modifier.size(width.dp, 44.dp), enabled = state != State.Disabled, palette = palette) {
                Text("Continue", style = TextStyle(fontFamily = Geist))
            }
        }
    }
    film.use {
        it.run(2.2f).close()
        if (state == State.Focused) it.tab()
        if (hasPointer) {
            for (part in 0..18) {
                it.point(pointerX - (18 - part) * 1.5f, pointerY + (18 - part) * 0.4f)
                it.frame().close()
            }
            it.run(0.5f).close()
        }
        if (state == State.Pressed) {
            it.press(pointerX, pointerY)
            return it.run(0.2f)
        }
        return it.run(0.7f)
    }
}

/** A page with texts, and pictures put on top of it. */
private class Page(private val width: Int, private val height: Int) {
    private val texts = mutableListOf<@Composable () -> Unit>()
    private val pictures = mutableListOf<Triple<Image, Float, Float>>()

    fun ground(top: Int, bottom: Int, color: Color) {
        texts += { Box(Modifier.offset(0.dp, top.dp).size(width.dp, (bottom - top).dp).background(color)) }
    }

    fun text(text: String, x: Float, y: Float, color: Color, size: Int = 13) {
        texts += {
            val style = TextStyle(color = color, fontFamily = Geist, fontSize = size.sp, fontWeight = FontWeight.Medium)
            BasicText(text, Modifier.offset(x.dp, y.dp), style = style)
        }
    }

    fun picture(image: Image, x: Float, y: Float) {
        pictures += Triple(image, x, y)
    }

    fun draw(): Image {
        val ground = Film(width, height, SCALE) { Box(Modifier.fillMaxSize()) { texts.forEach { it() } } }.use { it.run(0.1f) }
        val surface = Surface.makeRasterN32Premul((width * SCALE).toInt(), (height * SCALE).toInt())
        surface.canvas.drawImage(ground, 0f, 0f)
        for ((image, x, y) in pictures) surface.canvas.drawImage(image, x * SCALE, y * SCALE)
        return surface.makeImageSnapshot()
    }
}

/** Every palette in every state, on a dark and on a light page. */
fun overview(): Image {
    val palettes = listOf(
        "Lagoon" to Palette.Lagoon,
        "Ember" to Palette.Ember,
        "Meadow" to Palette.Meadow,
        "Peony" to Palette.Peony,
        "Reef" to Palette.Reef,
        "Frost" to Palette.Frost,
    )
    val half = 498
    val page = Page(width = 1240, height = 2 * half)
    listOf(Dark to Color(0xFF8F8F8F), Light to Color(0xFF6B6B6B)).forEachIndexed { index, (ground, gray) ->
        val top = index * half
        page.ground(top, top + half, ground)
        State.entries.forEachIndexed { column, state ->
            val left = 136f + column * 212f
            page.text(state.name, left, top + 40f, gray)
            palettes.forEachIndexed { row, (name, palette) ->
                val rowTop = top + 76f + row * 64f
                if (column == 0) page.text(name, 48f, rowTop + 13f, gray)
                page.picture(cell(palette, state, ground), left - 14f, rowTop - 14f)
            }
        }
    }
    return page.draw()
}

/** What `ftch add @ftch/colors:pr-1` changes: the sample with the palette of the release and of the pull request. */
fun releaseAndPullRequest(): Image {
    val page = Page(width = 1240, height = 440)
    page.ground(0, 440, Color(0xFF111111))
    listOf("@ftch/colors" to Palette.Lagoon, "@ftch/colors:pr-1" to Palette.Ember).forEachIndexed { column, (name, palette) ->
        val left = 40f + column * 590f
        page.text(name, left, 28f, Color(0xFFEDEDED), size = 15)
        val app = Film(570, 338, SCALE) { App(palette) }.use { it.run(2.2f) }
        page.picture(app, left, 62f)
    }
    return page.draw()
}
