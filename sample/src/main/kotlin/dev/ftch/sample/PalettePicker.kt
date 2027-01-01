package dev.ftch.sample

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.ftch.colors.Palette
import dev.ftch.colors.gradient

private val Palettes = mapOf(
    "Lagoon" to Palette.Lagoon,
    "Ember" to Palette.Ember,
    "Meadow" to Palette.Meadow,
    "Peony" to Palette.Peony,
    "Reef" to Palette.Reef,
    "Frost" to Palette.Frost,
)

@Composable
fun PalettePicker(selected: Palette, onSelect: (Palette) -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((name, palette) in Palettes) {
                Swatch(name, palette, isSelected = palette == selected, onClick = { onSelect(palette) })
            }
        }
        BasicText(Palettes.entries.first { it.value == selected }.key, style = Theme.Label)
    }
}

@Composable
private fun Swatch(name: String, palette: Palette, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .selectable(isSelected, interactionSource = null, indication = null, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name }
            .border(1.5.dp, if (isSelected) Theme.Text else Color.Transparent, RoundedCornerShape(10.dp))
            .padding(4.dp)
            .size(32.dp)
            .gradient(palette, RoundedCornerShape(6.dp)),
    )
}
