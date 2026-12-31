package dev.ftch.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.ftch.colors.GradientButton
import dev.ftch.colors.Palette
import dev.ftch.colors.gradient

private val Palettes = with(Palette) { listOf(Lagoon, Ember, Meadow, Peony, Reef, Frost) }

private val TitleStyle = TextStyle(color = Color(0xFFEDEDED), fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
private val HintStyle = TextStyle(color = Color(0xFFA1A1A1), fontSize = 15.sp)

@Composable
fun App() {
    var palette by remember { mutableStateOf(Palette.Default) }
    var clicks by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        verticalArrangement = Arrangement.spacedBy(36.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText("Good colors, one line of code", style = TitleStyle)
            BasicText("Clicks: $clicks", style = HintStyle)
        }
        GradientButton("Continue", onClick = { clicks++ }, modifier = Modifier.width(240.dp), palette = palette)
        PalettePicker(selected = palette, onSelect = { palette = it })
    }
}

@Composable
private fun PalettePicker(selected: Palette, onSelect: (Palette) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for (palette in Palettes) {
            val borderColor = if (palette == selected) Color.White else Color.Transparent
            Box(
                Modifier
                    .clickable(interactionSource = null, indication = null) { onSelect(palette) }
                    .border(1.5.dp, borderColor, RoundedCornerShape(10.dp))
                    .padding(4.dp)
                    .size(32.dp)
                    .gradient(palette, RoundedCornerShape(6.dp)),
            )
        }
    }
}
