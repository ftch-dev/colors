package dev.ftch.colors

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/** A ring outside the surface, in a tone that stands out on black and on white. */
internal fun DrawScope.drawFocus(stage: Stage, color: Color) {
    val focus = stage.focus.value
    if (focus < 0.01f) return
    val line = stage.dp(2f)
    val gap = stage.dp(3f) * focus
    drawOutline(
        outline = stage.outlineInside(-gap - line / 2 + stage.dp(1f)),
        color = color.copy(alpha = focus.coerceIn(0f, 1f)),
        style = Stroke(line),
    )
}

/** The palette's deepest color, as dark or light as it takes for 3:1 against black and against white. */
internal fun focusColorOf(palette: Palette): Color {
    val (_, greenRed, blueYellow) = oklabOf(palette.colors.first())
    var low = 0f
    var high = 1f
    repeat(12) {
        val middle = (low + high) / 2
        if (luminance(Color(oklabToArgb(middle, greenRed, blueYellow))) < 0.19f) low = middle else high = middle
    }
    return Color(oklabToArgb(high, greenRed, blueYellow))
}
