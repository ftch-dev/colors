package dev.ftch.colors

import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import dev.ftch.colors.internal.GradientElement

/**
 * Draws a moving gradient behind the content. It follows the pointer, and rests while it can't be seen or the
 * system asks for less motion.
 *
 * ```
 * Box(Modifier.size(320.dp, 180.dp).gradient(Palette.Ember, RoundedCornerShape(16.dp)))
 * ```
 *
 * @param palette the colors of the gradient.
 * @param shape the shape of the gradient. The content isn't clipped to it.
 * @param enabled whether the gradient has its colors, moves and follows the pointer.
 */
public fun Modifier.gradient(
    palette: Palette = Palette.Default,
    shape: Shape = RectangleShape,
    enabled: Boolean = true,
): Modifier = this
    .then(GradientElement(palette, shape, enabled))
    .border(1.dp, EdgeBrush, shape)

private val EdgeBrush = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.42f),
    0.5f to Color.White.copy(alpha = 0.1f),
    1f to Color.Black.copy(alpha = 0.08f),
)
