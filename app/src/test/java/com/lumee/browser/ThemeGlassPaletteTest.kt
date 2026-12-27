package com.lumee.browser

import com.lumee.browser.data.model.AccentColorPreset
import com.lumee.browser.data.model.ThemeMode
import com.lumee.browser.ui.theme.buildLumeeGlassPalette
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeGlassPaletteTest {

    @Test
    fun allFourThemesProvideDistinctTranslucentGlassTokens() {
        val light = buildLumeeGlassPalette(ThemeMode.LIGHT, AccentColorPreset.SOFT_BLUE)
        val dark = buildLumeeGlassPalette(ThemeMode.DARK, AccentColorPreset.SOFT_BLUE)
        val darkGrey = buildLumeeGlassPalette(ThemeMode.GREY, AccentColorPreset.SOFT_BLUE)
        val orange = buildLumeeGlassPalette(ThemeMode.ORANGE, AccentColorPreset.SOFT_BLUE)

        val palettes = listOf(light, dark, darkGrey, orange)
        palettes.forEach { p ->
            assertTrue(p.barFill.alpha < 1f)
            assertTrue(p.floatingFill.alpha < 1f)
            assertTrue(p.cardFill.alpha < 1f)
            assertTrue(p.tileFill.alpha < 1f)
        }

        // Verify all 4 themes remain distinct
        assertNotEquals(light.cardFill, dark.cardFill)
        assertNotEquals(dark.cardFill, darkGrey.cardFill)
        assertNotEquals(light.floatingFill, orange.floatingFill)
        assertNotEquals(darkGrey.barFill, dark.barFill)
    }
}
