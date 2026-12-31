package dev.ftch.colors

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

internal val allPalettes = mapOf(
    "Lagoon" to Palette.Lagoon,
    "Ember" to Palette.Ember,
    "Meadow" to Palette.Meadow,
    "Peony" to Palette.Peony,
    "Reef" to Palette.Reef,
    "Frost" to Palette.Frost,
)

class PaletteTest {
    @Test
    fun textIsReadableOnEveryMixedColor() {
        for ((name, palette) in allPalettes) {
            val least = palette.ramp.leastContrastWith(palette.contentColor(Look.Flow))
            assertTrue(least >= 4.5f, "$name has places with a contrast of only $least")
        }
    }

    @Test
    fun noMixtureIsGrayerThanTheColorsNextToIt() {
        for ((name, palette) in allPalettes) {
            palette.colors.zipWithNext().forEachIndexed { index, (from, to) ->
                val floor = min(chromaOf(from), chromaOf(to))
                for (step in 0..20) {
                    val fraction = (index + step / 20f) / (palette.colors.size - 1)
                    val chroma = chromaOf(palette.colorAt(fraction))
                    assertTrue(chroma >= floor * 0.9f, "$name turns gray at $fraction: $chroma, not $floor")
                }
            }
        }
    }

    @Test
    fun focusRingStandsOutOnBlackAndOnWhite() {
        for ((name, palette) in allPalettes) {
            val ring = luminance(palette.focusColor)
            assertTrue(contrast(ring, 0f) >= 3f && contrast(ring, 1f) >= 3f, "$name: ${palette.focusColor}")
        }
    }

    @Test
    fun oklabAgreesWithCompose() {
        for (color in allPalettes.values.flatMap { it.colors }) {
            val expected = color.convert(ColorSpaces.Oklab)
            val actual = oklabOf(color)
            assertEquals(expected.red, actual[0], 0.002f)
            assertEquals(expected.green, actual[1], 0.002f)
            assertEquals(expected.blue, actual[2], 0.002f)
        }
    }

    @Test
    fun paletteEndsAndPassesThroughItsColors() {
        val palette = Palette(0xFF2C7DFF, 0xFF2CE0C8, 0xFFE6FBD0)
        assertEquals(palette.colors, listOf(0f, 0.5f, 1f).map(palette::colorAt).map { nearest(it, palette.colors) })
    }

    @Test
    fun oneColorIsNoPalette() {
        assertFailsWith<IllegalArgumentException> { Palette(listOf(Color.Red)) }
    }

    /** The one of [colors] that differs from [color] by no more than rounding, or [color] itself. */
    private fun nearest(color: Color, colors: List<Color>): Color = colors.firstOrNull {
        val apart = listOf(it.red - color.red, it.green - color.green, it.blue - color.blue)
        apart.all { part -> part * part < 0.0002f }
    } ?: color
}
