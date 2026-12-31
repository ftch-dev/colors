package dev.ftch.colors

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A button with a [text] on a moving gradient.
 *
 * ```
 * GradientButton("Continue", onClick = { save() })
 * ```
 *
 * @param textStyle the style of the text. Its color is always the one that fits the [palette].
 */
@Composable
public fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    palette: Palette = Palette.Default,
    shape: Shape = GradientButtonDefaults.Shape,
    contentPadding: PaddingValues = GradientButtonDefaults.ContentPadding,
    textStyle: TextStyle = GradientButtonDefaults.TextStyle,
    interactionSource: MutableInteractionSource? = null,
) {
    GradientButton(onClick, modifier, enabled, palette, shape, contentPadding, interactionSource) {
        BasicText(
            text = text,
            style = textStyle.copy(color = palette.contentColor),
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
        )
    }
}

/**
 * A button with any [content] on a moving gradient.
 *
 * @param content what the button shows, in a row. Use [Palette.contentColor] for its text and icons.
 */
@Composable
public fun GradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    palette: Palette = Palette.Default,
    shape: Shape = GradientButtonDefaults.Shape,
    contentPadding: PaddingValues = GradientButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by source.collectIsPressedAsState()
    val isFocused by source.collectIsFocusedAsState()
    val isKeyboardFocused = isFocused && LocalInputModeManager.current.inputMode == InputMode.Keyboard

    val scale by animateFloatAsState(
        targetValue = if (isPressed) PRESSED_SCALE else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
    )
    val alpha by animateFloatAsState(if (enabled) 1f else DISABLED_ALPHA)

    Row(
        modifier = modifier
            .defaultMinSize(minWidth = 64.dp, minHeight = 44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .then(if (isKeyboardFocused) Modifier.focusRing(palette.focusColor, shape) else Modifier)
            .gradient(palette, shape, enabled)
            .border(1.dp, EdgeBrush, shape)
            .clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** The default values of [GradientButton]. */
public object GradientButtonDefaults {
    public val Shape: Shape = RoundedCornerShape(10.dp)

    public val ContentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 10.dp)

    public val TextStyle: TextStyle = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
    )
}

private fun Modifier.focusRing(color: Color, shape: Shape) = drawBehind {
    inset(-3.dp.toPx()) {
        drawOutline(shape.createOutline(size, layoutDirection, this), color, style = Stroke(2.dp.toPx()))
    }
}

private val EdgeBrush = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.42f),
    0.5f to Color.White.copy(alpha = 0.1f),
    1f to Color.Black.copy(alpha = 0.08f),
)

private const val PRESSED_SCALE = 0.97f
private const val DISABLED_ALPHA = 0.7f
