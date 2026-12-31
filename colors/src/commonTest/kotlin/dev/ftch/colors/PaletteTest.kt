package dev.ftch.colors

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

internal val builtInPalettes = with(Palette) { listOf(Lagoon, Ember, Meadow, Peony, Reef, Frost) }

class PaletteTest {
    @Test
    fun contentIsReadableOnTheWholeRamp() {
        for (palette in builtInPalettes) {
            val lowest = palette.ramp.minOf { contrast(Color(it), palette.contentColor) }
            assertTrue(lowest >= 4.5f, "$palette: $lowest")
        }
    }

    @Test
    fun focusColorIsVisibleOnBlackAndOnWhite() {
        for (palette in builtInPalettes) {
            for (page in listOf(Color.Black, Color.White)) {
                val contrast = contrast(palette.focusColor, page)
                assertTrue(contrast >= 3f, "$palette on $page: $contrast")
            }
        }
    }

    @Test
    fun rampStartsAndEndsWithItsColors() {
        val palette = Palette(0xFF2C7DFF, 0x002CE0C8, 0xFFE6FBD0)
        assertEquals(Color(0xFF2C7DFF).toArgb(), palette.ramp.first())
        assertEquals(Color(0xFFE6FBD0).toArgb(), palette.ramp.last())
        assertTrue(palette.ramp.all { Color(it).alpha == 1f })
    }

    @Test
    fun oneColorIsNotEnough() {
        assertFailsWith<IllegalArgumentException> { Palette(listOf(Color.Red)) }
    }
}
