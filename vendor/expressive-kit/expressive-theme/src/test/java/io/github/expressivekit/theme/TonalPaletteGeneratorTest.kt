package io.github.expressivekit.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TonalPaletteGeneratorTest {

    @Test
    fun generatedPaletteRespectsLightDarkDuskOledModes() {
        val palette = TonalPaletteGenerator.fromSeed(
            id = "test",
            name = "Test",
            seed = Color(0xFF3F51B5),
        )
        assertTrue(palette.light.isLight)
        assertFalse(palette.dark.isLight)
        assertFalse(palette.dusk.isLight)
        assertFalse(palette.oled.isLight)

        assertEquals(Color.Black, palette.oled.surface)
        assertEquals(Color.Black, palette.oled.background)
        assertNotEquals(palette.dark.surface, palette.dusk.surface)
    }

    @Test
    fun highContrastProducesStrongerPrimarySeparation() {
        val std = TonalPaletteGenerator.fromSeed("s", "S", Color(0xFF006E9C), contrast = ExpressiveContrastLevel.STANDARD)
        val high = TonalPaletteGenerator.fromSeed("h", "H", Color(0xFF006E9C), contrast = ExpressiveContrastLevel.HIGH)

        assertNotEquals(std.light.primary, high.light.primary)
        assertNotEquals(std.dark.primary, high.dark.primary)
    }

    @Test
    fun tonalPairReturnsDistinctContainerAndContentColors() {
        val (bgLight, fgLight) = TonalPaletteGenerator.tonalPair(Color(0xFF10B981), isLight = true)
        val (bgDark, fgDark) = TonalPaletteGenerator.tonalPair(Color(0xFF10B981), isLight = false)
        assertNotEquals(bgLight, fgLight)
        assertNotEquals(bgDark, fgDark)
    }
}
