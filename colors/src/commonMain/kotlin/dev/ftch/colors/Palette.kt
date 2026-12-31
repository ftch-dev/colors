package dev.ftch.colors

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/**
 * Colors that belong together, ordered from the deepest to the lightest.
 *
 * Between two neighbors the colors are mixed in OKLab, so that the way from one to the other keeps its
 * color and its brightness changes evenly:
 *
 * ```
 * val Harbor = Palette(0xFF2C7DFF, 0xFF2CE0C8, 0xFFE6FBD0)
 * ```
 *
 * @param colors two colors or more. Transparency is ignored.
 */
@Immutable
public class Palette(colors: List<Color>) {
    /** The same from plain numbers: `Palette(0xFF2C7DFF, 0xFF2CE0C8, 0xFFE6FBD0)`. */
    public constructor(vararg argb: Long) : this(argb.map(::Color))

    internal val colors: List<Color> = colors.map { it.copy(alpha = 1f) }

    internal val ramp: Ramp by lazy(LazyThreadSafetyMode.PUBLICATION) { Ramp.of(this.colors) }

    internal val focusColor: Color by lazy(LazyThreadSafetyMode.PUBLICATION) { focusColorOf(this) }

    init {
        require(colors.size >= 2) { "A palette needs at least two colors, this one has ${colors.size}." }
    }

    /** The color at [fraction] of the way from the first color to the last one. */
    internal fun colorAt(fraction: Float): Color = Color(ramp.argbAt(fraction))

    /**
     * The color for text and icons on a surface with this palette.
     *
     * It reaches a contrast of at least 4.5:1 on every palette of this library. For your own palettes it is
     * the better one of black and white, so avoid palettes that go from very dark to very light.
     */
    public val contentColor: Color by lazy(LazyThreadSafetyMode.PUBLICATION) {
        if (ramp.leastContrastWith(Ink) >= ramp.leastContrastWith(Color.White)) Ink else Color.White
    }

    override fun equals(other: Any?): Boolean = this === other || other is Palette && colors == other.colors

    override fun hashCode(): Int = colors.hashCode()

    override fun toString(): String =
        colors.joinToString(prefix = "Palette(", postfix = ")") { "#" + it.toArgb().toHexString().takeLast(6).uppercase() }

    /** Palettes that were tuned by hand. */
    public companion object {
        /** Deep water to white sand: blue, azure, turquoise, pale mint. */
        public val Lagoon: Palette =
            Palette(0xFF2B7BFF, 0xFF1DB4FF, 0xFF2FE6CB, 0xFFD0FCE4)

        /** Glowing coal: red, orange, amber, pale gold. */
        public val Ember: Palette =
            Palette(0xFFFF4B5C, 0xFFFF7A2F, 0xFFFFB627, 0xFFFFEBB0)

        /** A field in May: emerald, green, lime, pale yellow. */
        public val Meadow: Palette =
            Palette(0xFF12B377, 0xFF4ADE80, 0xFFB9F04A, 0xFFF5FBC2)

        /** Petals: pink, rose, peach, cream. */
        public val Peony: Palette =
            Palette(0xFFFF5C93, 0xFFFF8E9E, 0xFFFFBFA3, 0xFFFFEBD6)

        /** Two shores: teal and coral, with pale sand between them. */
        public val Reef: Palette =
            Palette(0xFF17B8B0, 0xFF6FE0B4, 0xFFFFDC8C, 0xFFFF7D5C)

        /** Almost no color: steel, silver, white. */
        public val Frost: Palette =
            Palette(0xFF8A95A5, 0xFFBCC6D2, 0xFFE6EBF0, 0xFFFFFFFF)

        /** The palette of everything that doesn't name one. */
        public val Default: Palette = Lagoon
    }
}

private val Ink = Color(0xFF0A0A0A)

/** A color of the palette, as dark or light as it takes for 3:1 against black and against white. */
private fun focusColorOf(palette: Palette): Color {
    val (_, greenRed, blueYellow) = oklabOf(palette.colorAt(1 / 3f))
    var low = 0f
    var high = 1f
    repeat(12) {
        val middle = (low + high) / 2
        if (luminance(Color(oklabToArgb(middle, greenRed, blueYellow))) < 0.19f) low = middle else high = middle
    }
    return Color(oklabToArgb(high, greenRed, blueYellow))
}
