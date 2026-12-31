package dev.ftch.colors

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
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
 * @param shape the shape that the gradient and the content are clipped to.
 * @param enabled whether the gradient has its colors, moves and follows the pointer.
 */
public fun Modifier.gradient(
    palette: Palette = Palette.Default,
    shape: Shape = RectangleShape,
    enabled: Boolean = true,
): Modifier = this
    .clip(shape)
    .then(GradientElement(palette, enabled))
