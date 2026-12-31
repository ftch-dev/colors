package dev.ftch.colors

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

/**
 * The colors of a gradient, from the deepest to the lightest.
 *
 * ```
 * val Harbor = Palette(0xFF2C7DFF, 0xFF2CE0C8, 0xFFE6FBD0)
 * ```
 *
 * @param colors two or more colors. Their transparency is ignored.
 */
@Immutable
public class Palette(colors: List<Color>) {
    public constructor(vararg argb: Long) : this(argb.map(::Color))

    init {
        require(colors.size >= 2) { "A palette needs at least two colors, but got ${colors.size}." }
    }

    internal val colors: List<Color> = colors.map { it.copy(alpha = 1f) }

    /** The gradient as a lookup table of ARGB values. */
    internal val ramp: IntArray by lazy { IntArray(RAMP_SIZE) { colorAt(it / (RAMP_SIZE - 1f)).toArgb() } }

    /**
     * The color for text and icons on this palette: near-black or white, whichever is easier to read.
     * The contrast is at least 4.5:1 on all built-in palettes.
     */
    public val contentColor: Color = listOf(NearBlack, Color.White).maxBy { content ->
        this.colors.minOf { contrast(it, content) }
    }

    /** Visible on light and on dark pages. */
    internal val focusColor: Color = lerp(this.colors.first(), Color.Black, 0.2f)

    private fun colorAt(fraction: Float): Color {
        val position = fraction * colors.lastIndex
        val index = position.toInt().coerceAtMost(colors.lastIndex - 1)
        val step = position - index
        // Eased, because a sharp turn at a color would be visible as a line.
        return lerp(colors[index], colors[index + 1], step * step * (3 - 2 * step))
    }

    override fun equals(other: Any?): Boolean = other is Palette && colors == other.colors

    override fun hashCode(): Int = colors.hashCode()

    override fun toString(): String = "Palette($colors)"

    public companion object {
        /** Blue, azure, turquoise, mint. */
        public val Lagoon: Palette = Palette(0xFF2B7BFF, 0xFF1DB4FF, 0xFF2FE6CB, 0xFFD0FCE4)

        /** Red, orange, amber, pale gold. */
        public val Ember: Palette = Palette(0xFFFF4B5C, 0xFFFF7A2F, 0xFFFFB627, 0xFFFFEBB0)

        /** Emerald, green, lime, pale yellow. */
        public val Meadow: Palette = Palette(0xFF12B377, 0xFF4ADE80, 0xFFB9F04A, 0xFFF5FBC2)

        /** Pink, rose, peach, cream. */
        public val Peony: Palette = Palette(0xFFFF5C93, 0xFFFF8E9E, 0xFFFFBFA3, 0xFFFFEBD6)

        /** Teal, mint, sand, coral. */
        public val Reef: Palette = Palette(0xFF17B8B0, 0xFF6FE0B4, 0xFFFFDC8C, 0xFFFF7D5C)

        /** Steel, silver and white. */
        public val Frost: Palette = Palette(0xFF8A95A5, 0xFFBCC6D2, 0xFFE6EBF0, 0xFFFFFFFF)

        public val Default: Palette = Lagoon
    }
}

private const val RAMP_SIZE = 256

private val NearBlack = Color(0xFF0A0A0A)

/** The contrast ratio of WCAG, from 1 to 21. */
internal fun contrast(first: Color, second: Color): Float {
    val lighter = maxOf(first.luminance(), second.luminance())
    val darker = minOf(first.luminance(), second.luminance())
    return (lighter + 0.05f) / (darker + 0.05f)
}
