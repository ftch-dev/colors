package dev.ftch.colors

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.max
import kotlin.math.sqrt

private const val POINTS = 160

/** The border of any shape as a chain of points: how far away it is, and where along it the nearest point lies. */
internal class Contour(outline: Outline) {
    private val xs = FloatArray(POINTS)
    private val ys = FloatArray(POINTS)

    /** The length of the border in pixels. */
    val length: Float

    /** Pixels between the last measured point and the border: positive inside, negative outside. */
    var depth = 0f
        private set

    /** The place of the nearest point on the border, from 0 to 1 around it. */
    var place = 0f
        private set

    init {
        val measure = PathMeasure()
        measure.setPath(Path().apply { addOutline(outline) }, forceClosed = true)
        length = measure.length
        for (index in 0 until POINTS) {
            val position = measure.getPosition(length * index / POINTS)
            xs[index] = position.x
            ys[index] = position.y
        }
    }

    /** Fills [depth] and [place] for one point. */
    fun measure(x: Float, y: Float) {
        var nearest = Float.MAX_VALUE
        var inside = false
        var from = POINTS - 1
        for (to in 0 until POINTS) {
            val startX = xs[from]
            val startY = ys[from]
            val alongX = xs[to] - startX
            val alongY = ys[to] - startY
            if ((startY > y) != (ys[to] > y) && x < alongX * (y - startY) / alongY + startX) inside = !inside
            val squared = alongX * alongX + alongY * alongY
            val part = if (squared == 0f) 0f else {
                (((x - startX) * alongX + (y - startY) * alongY) / squared).coerceIn(0f, 1f)
            }
            val awayX = x - startX - alongX * part
            val awayY = y - startY - alongY * part
            val away = awayX * awayX + awayY * awayY
            if (away < nearest) {
                nearest = away
                place = ((from + part) / POINTS) % 1f
            }
            from = to
        }
        depth = if (inside) sqrt(nearest) else -sqrt(nearest)
    }
}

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
