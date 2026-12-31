import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import dev.ftch.colors.Look
import dev.ftch.colors.Palette
import dev.ftch.colors.gradient
import org.jetbrains.skia.Image
import org.jetbrains.skia.Surface

private const val SCALE = 2f

enum class State { Rest, Hover, Pressed, Focused, Disabled }

private val Dark = Color.Black
private val Light = Color.White

/** One button in one state, with some of the page around it. */
private fun cell(look: Look, palette: Palette, state: State, page: Color, width: Int = 200, scale: Float = SCALE): Image {
    val margin = 14
    // Off the label, where the squares have something to part.
    val pointerX = margin + width * 0.2f
    val pointerY = margin + 25f
    val hasPointer = state == State.Hover || state == State.Pressed
    val film = Film(width + 2 * margin, 44 + 2 * margin, scale) {
        Box(
            Modifier.fillMaxSize().background(page).drawWithContent {
                drawContent()
                if (hasPointer) {
                    drawCursor(Offset(pointerX, pointerY) * density, if (state == State.Pressed) 1f else 0f)
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            GradientButton({}, Modifier.size(width.dp, 44.dp), enabled = state != State.Disabled, palette = palette, look = look) {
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
private class Page(private val width: Int, private val height: Int, private val scale: Float = SCALE) {
    private val texts = mutableListOf<@Composable () -> Unit>()
    private val pictures = mutableListOf<Triple<Image, Float, Float>>()

    fun ground(top: Int, bottom: Int, color: Color) {
        texts += { Box(Modifier.offset(0.dp, top.dp).size(width.dp, (bottom - top).dp).background(color)) }
    }

    fun text(text: String, x: Float, y: Float, color: Color, size: Int = 13, weight: FontWeight = FontWeight.Medium) {
        texts += {
            val style = TextStyle(color = color, fontFamily = Geist, fontSize = size.sp, fontWeight = weight)
            BasicText(text, Modifier.offset(x.dp, y.dp), style = style)
        }
    }

    fun picture(image: Image, x: Float, y: Float) {
        pictures += Triple(image, x, y)
    }

    fun draw(): Image {
        val ground = Film(width, height, scale) { Box(Modifier.fillMaxSize()) { texts.forEach { it() } } }.use { it.run(0.1f) }
        val surface = Surface.makeRasterN32Premul((width * scale).toInt(), (height * scale).toInt())
        surface.canvas.drawImage(ground, 0f, 0f)
        for ((image, x, y) in pictures) surface.canvas.drawImage(image, x * scale, y * scale)
        return surface.makeImageSnapshot()
    }
}

/** Every state of one look, in two palettes, on a dark and on a light page. */
fun stateSheet(look: Look): Image {
    val palettes = listOf(Palette.Lagoon, Palette.Ember)
    val half = 236
    val page = Page(width = 1264, height = 2 * half)
    listOf(Dark, Light).forEachIndexed { half1, ground ->
        val top = half1 * half
        page.ground(top, top + half, ground)
        State.entries.forEachIndexed { column, state ->
            val left = 48f + column * 242f
            page.text(state.name, left, top + 36f, Color(0xFF8F8F8F).takeIf { ground == Dark } ?: Color(0xFF6B6B6B))
            palettes.forEachIndexed { row, palette ->
                page.picture(cell(look, palette, state, ground), left - 14f, top + 74f - 14f + row * 76f)
            }
        }
    }
    return page.draw()
}

/** The three looks next to each other: at rest, under the pointer, and as a surface. */
fun comparison(): Image {
    val page = Page(width = 1200, height = 520)
    page.ground(0, 520, Dark)
    Look.entries.forEachIndexed { column, look ->
        val left = 60f + column * 370f
        page.text("${"ABC"[column]}", left, 48f, Color(0xFFEDEDED), size = 22, weight = FontWeight.SemiBold)
        page.text(look.name, left + 26f, 48f, Color(0xFF8F8F8F), size = 22)
        listOf(Palette.Lagoon, Palette.Ember).forEachIndexed { row, palette ->
            val state = if (row == 0) State.Rest else State.Hover
            page.picture(cell(look, palette, state, Dark, width = 340), left - 14f, 108f - 14f + row * 68f)
        }
        page.picture(surface(look, Palette.Lagoon, 340, 200), left, 252f)
    }
    return page.draw()
}

private fun surface(look: Look, palette: Palette, width: Int, height: Int): Image =
    Film(width, height, SCALE) { Box(Modifier.fillMaxSize().gradient(palette, look)) }.use { it.run(2.2f) }

/** What `ftch add @ftch/colors:pr-1` changes: the sample with the palette of the release and of the pull request. */
fun releaseAndPullRequest(look: Look): Image {
    val page = Page(width = 1240, height = 500)
    page.ground(0, 500, Color(0xFF111111))
    listOf("@ftch/colors" to Palette.Lagoon, "@ftch/colors:pr-1" to Palette.Ember).forEachIndexed { column, (name, palette) ->
        val left = 40f + column * 590f
        page.text(name, left, 28f, Color(0xFFEDEDED), size = 15)
        val app = Film(570, 410, SCALE) { App(look, palette) }.use { it.run(2.2f) }
        page.picture(app, left, 62f)
    }
    return page.draw()
}

/** All palettes in all looks, on buttons that are as wide as their label asks for. */
fun paletteSheet(): Image {
    val palettes = listOf(
        "Lagoon" to Palette.Lagoon,
        "Ember" to Palette.Ember,
        "Meadow" to Palette.Meadow,
        "Peony" to Palette.Peony,
        "Reef" to Palette.Reef,
        "Frost" to Palette.Frost,
    )
    return Film(1100, 80 + palettes.size * 64, SCALE) {
        Column(
            Modifier.fillMaxSize().background(Dark).padding(48.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            for ((name, palette) in palettes) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    val style = TextStyle(color = Color(0xFF8F8F8F), fontFamily = Geist, fontSize = 13.sp)
                    BasicText(name, Modifier.width(76.dp), style = style)
                    for (look in Look.entries) for (label in listOf("Continue", "Create account")) {
                        GradientButton({}, palette = palette, look = look) {
                            Text(label, style = TextStyle(fontFamily = Geist))
                        }
                    }
                }
            }
        }
    }.use { it.run(2.2f) }
}
