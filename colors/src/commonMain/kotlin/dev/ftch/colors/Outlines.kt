package dev.ftch.colors

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.max

/** The outline of this shape, moved inwards on all sides by [inset] pixels, or outwards if it is negative. */
internal fun Shape.outlineInside(
    inset: Float,
    size: Size,
    layoutDirection: LayoutDirection,
    density: Density,
): Outline = when (val outline = createOutline(size, layoutDirection, density)) {
    is Outline.Rectangle -> Outline.Rectangle(outline.rect.deflate(inset))
    is Outline.Rounded -> Outline.Rounded(outline.roundRect.inside(inset))
    is Outline.Generic -> {
        val smaller = Size(max(0f, size.width - 2 * inset), max(0f, size.height - 2 * inset))
        val path = Path().apply { addOutline(createOutline(smaller, layoutDirection, density)) }
        Outline.Generic(path.apply { translate(Offset(inset, inset)) })
    }
}

private fun RoundRect.inside(inset: Float) = RoundRect(
    left = left + inset,
    top = top + inset,
    right = right - inset,
    bottom = bottom - inset,
    topLeftCornerRadius = topLeftCornerRadius.less(inset),
    topRightCornerRadius = topRightCornerRadius.less(inset),
    bottomRightCornerRadius = bottomRightCornerRadius.less(inset),
    bottomLeftCornerRadius = bottomLeftCornerRadius.less(inset),
)

private fun CornerRadius.less(inset: Float) =
    if (x == 0f || y == 0f) this else CornerRadius(max(0f, x - inset), max(0f, y - inset))
