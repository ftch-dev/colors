package dev.ftch.colors

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A button on a moving gradient.
 *
 * ```
 * GradientButton(onClick = { save() }) { Text("Continue") }
 * ```
 *
 * It answers the pointer, a finger and the keyboard, and shows a ring when the keyboard brings the focus.
 *
 * @param onClick called on a click, a tap, or a press of Enter or Space.
 * @param modifier applied to the button itself.
 * @param enabled whether it can be clicked. Otherwise it loses its colors and holds still.
 * @param palette the colors.
 * @param look how the colors are drawn.
 * @param shape the shape of the button.
 * @param contentPadding the space between the border and the content.
 * @param interactionSource what happens to the button, if you want to follow it.
 * @param content the label, in a row. [GradientButtonScope.Text] already has the right color.
 */
@Composable
public fun GradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    palette: Palette = Palette.Default,
    look: Look = Look.Flow,
    shape: Shape = DefaultShape,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable GradientButtonScope.() -> Unit,
) {
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val label = remember { LabelPlace() }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 64.dp, minHeight = 44.dp)
            .then(GradientElement(palette, look, shape, enabled, interactions, label))
            .clickable(interactions, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.onPlaced { label.coordinates = it },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GradientButtonScope(this, palette.contentColor(look)).content()
        }
    }
}

/** The inside of a [GradientButton]: a row with a text that fits the gradient. */
@Immutable
public class GradientButtonScope internal constructor(
    row: RowScope,
    /** The color that stays readable on this button, for icons and texts of your own. */
    public val contentColor: Color,
) : RowScope by row {

    /** One line of text in [contentColor]. */
    @Composable
    public fun Text(text: String, modifier: Modifier = Modifier, style: TextStyle = TextStyle.Default) {
        BasicText(
            text = text,
            modifier = modifier,
            style = LabelStyle.merge(TextStyle(color = contentColor)).merge(style),
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
        )
    }
}

private val LabelStyle = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
