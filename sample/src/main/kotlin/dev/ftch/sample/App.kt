package dev.ftch.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.ftch.colors.GradientButton
import dev.ftch.colors.Palette

@Composable
fun App() {
    var clicks by remember { mutableIntStateOf(0) }
    var palette by remember { mutableStateOf(Palette.Default) }

    Column(
        modifier = Modifier.fillMaxSize().background(Theme.Background),
        verticalArrangement = Arrangement.spacedBy(40.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ClickCounter(clicks)
        GradientButton("Continue", onClick = { clicks++ }, modifier = Modifier.width(240.dp), palette = palette)
        PalettePicker(selected = palette, onSelect = { palette = it })
    }
}
