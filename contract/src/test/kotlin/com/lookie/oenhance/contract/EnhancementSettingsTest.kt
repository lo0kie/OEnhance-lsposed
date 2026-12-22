package com.lookie.oenhance.contract

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class EnhancementSettingsTest {
    @Test
    fun `appearance percentages snap to their configured ranges`() {
        assertEquals(70, normalizeUiScalePercent(10))
        assertEquals(75, normalizeUiScalePercent(73))
        assertEquals(150, normalizeUiScalePercent(999))

        assertEquals(80, normalizeFontSizePercent(10))
        assertEquals(125, normalizeFontSizePercent(127))
        assertEquals(130, normalizeFontSizePercent(999))
    }

    @Test
    fun `defaults describe the stock appearance`() {
        val settings = EnhancementSettings()

        assertEquals(100, settings.uiScalePercent)
        assertEquals(100, settings.fontSizePercent)
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertEquals(AccentColor.SYSTEM, settings.accentColor)
        assertEquals(AppLanguageMode.SYSTEM, settings.language)
        assertFalse(settings.isFeatureEnabled(EnhancementFeature.DARK_SPLASH))
        assertFalse(settings.isFeatureEnabled(EnhancementFeature.ICON_STYLE))
    }
}
