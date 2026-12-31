import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp

/** An arrow like the system's own, with its tip at [tip] (in pixels). */
fun DrawScope.drawCursor(tip: Offset, pressed: Float = 0f) {
    val arrow = Path().apply {
        moveTo(0f, 0f)
        lineTo(0f, 16.2f)
        lineTo(3.7f, 12.7f)
        lineTo(6.1f, 18.3f)
        lineTo(8.7f, 17.2f)
        lineTo(6.3f, 11.7f)
        lineTo(11.4f, 11.5f)
        close()
    }
    val size = 1.dp.toPx() * (1f - 0.1f * pressed)
    withTransform({
        translate(tip.x, tip.y)
        scale(size, size, Offset.Zero)
    }) {
        translateBy(0.4f, 0.8f) { drawPath(arrow, Color.Black.copy(alpha = 0.25f), style = Stroke(3f, join = StrokeJoin.Round)) }
        drawPath(arrow, Color.White, style = Stroke(2.4f, join = StrokeJoin.Round))
        drawPath(arrow, Color.Black)
    }
}

private inline fun DrawScope.translateBy(x: Float, y: Float, block: DrawScope.() -> Unit) =
    withTransform({ translate(x, y) }, block)
