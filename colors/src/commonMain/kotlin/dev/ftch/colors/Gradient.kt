package dev.ftch.colors

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

internal val DefaultShape: Shape = RoundedCornerShape(10.dp)

/**
 * Draws a moving gradient behind the content, in any [shape].
 *
 * ```
 * Box(Modifier.gradient(Palette.Ember).padding(24.dp)) {
 *     BasicText("Hello", style = TextStyle(color = Palette.Ember.contentColor(Look.Flow)))
 * }
 * ```
 *
 * The animation only draws: it causes no recomposition and no layout. It rests while the surface can't be seen,
 * and stands still if the system asks for less motion.
 *
 * @param palette the colors.
 * @param look how the colors are drawn.
 * @param shape the shape of the surface. The content isn't clipped to it.
 * @param enabled whether the surface has its colors and answers the pointer. It loses both slowly.
 * @param interactionSource shows the presses and the focus of something clickable. Without it, the surface
 * answers every press on itself.
 */
public fun Modifier.gradient(
    palette: Palette = Palette.Default,
    look: Look = Look.Flow,
    shape: Shape = DefaultShape,
    enabled: Boolean = true,
    interactionSource: InteractionSource? = null,
): Modifier = this then GradientElement(palette, look, shape, enabled, interactionSource, label = null)
