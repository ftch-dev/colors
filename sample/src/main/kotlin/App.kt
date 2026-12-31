import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.ftch.colors.GradientButton
import dev.ftch.colors.Look
import dev.ftch.colors.Palette
import dev.ftch.colors.gradient

val Geist = FontFamily(
    Font("font/Geist-Regular.ttf", FontWeight.Normal),
    Font("font/Geist-Medium.ttf", FontWeight.Medium),
    Font("font/Geist-SemiBold.ttf", FontWeight.SemiBold),
)

private val Palettes =
    listOf(Palette.Lagoon, Palette.Ember, Palette.Meadow, Palette.Peony, Palette.Reef, Palette.Frost)

@Composable
fun App(startLook: Look = Look.Flow, startPalette: Palette = Palette.Default) {
    var palette by remember { mutableStateOf(startPalette) }
    var look by remember { mutableStateOf(startLook) }
    var presses by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier.fillMaxSize().background(Color.Black).padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Label("Good colors, one line of code", size = 28, weight = FontWeight.SemiBold, color = Color(0xFFEDEDED))
        Spacer(Modifier.height(10.dp))
        Label(
            if (presses == 0) "Move the pointer over the button, then press it." else "Pressed $presses ${if (presses == 1) "time" else "times"}.",
            size = 15,
            color = Color(0xFFA1A1A1),
        )
        Spacer(Modifier.height(36.dp))
        GradientButton(onClick = { presses++ }, modifier = Modifier.width(240.dp), palette = palette, look = look) {
            Text("Continue", style = TextStyle(fontFamily = Geist))
        }
        Spacer(Modifier.height(44.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (choice in Palettes) {
                Swatch(choice, look, isChosen = choice == palette) { palette = choice }
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (choice in Look.entries) {
                Label(
                    text = choice.name,
                    size = 13,
                    weight = FontWeight.Medium,
                    color = if (choice == look) Color(0xFFEDEDED) else Color(0xFF8F8F8F),
                    modifier = Modifier.plainClick { look = choice }.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun Swatch(palette: Palette, look: Look, isChosen: Boolean, onChoose: () -> Unit) {
    val ring = if (isChosen) Color(0xFFEDEDED) else Color.Transparent
    Box(
        Modifier
            .plainClick(onChoose)
            .border(1.5.dp, ring, RoundedCornerShape(10.dp))
            .padding(4.dp)
            .size(32.dp)
            .gradient(palette, look, RoundedCornerShape(6.dp)),
    )
}

@Composable
private fun Modifier.plainClick(onClick: () -> Unit): Modifier =
    clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)

@Composable
private fun Label(
    text: String,
    size: Int,
    color: Color,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Normal,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(
            color = color,
            fontFamily = Geist,
            fontSize = size.sp,
            fontWeight = weight,
            letterSpacing = if (size > 20) (-0.6).sp else 0.sp,
            textAlign = TextAlign.Center,
        ),
    )
}
