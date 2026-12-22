package com.lookie.oenhance.contract

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnhancementSettingsTest {
    @Test
    fun `each implemented feature uses its own switch`() {
        val enabledCases =
            listOf(
                EnhancementFeature.STATUS_BAR_SECONDS to
                    EnhancementSettings(statusBarSecondsEnabled = true),
                EnhancementFeature.SKIP_INSTALLER_SCAN to
                    EnhancementSettings(skipInstallerScanEnabled = true),
                EnhancementFeature.NETWORK_SPEED_REFRESH_1S to
                    EnhancementSettings(networkSpeedRefresh1sEnabled = true),
                EnhancementFeature.REMOVE_VPN_NETWORK_WARNING to
                    EnhancementSettings(removeVpnNetworkWarningEnabled = true),
                EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY to
                    EnhancementSettings(disableThreeFingerAiMemoryEnabled = true),
            )

        enabledCases.forEach { (feature, settings) ->
            assertTrue(settings.isFeatureEnabled(feature))
            assertFalse(EnhancementSettings().isFeatureEnabled(feature))
        }
    }

    @Test
    fun `installer scan switch is independent from clock seconds`() {
        val settings =
            EnhancementSettings(
                statusBarSecondsEnabled = false,
                skipInstallerScanEnabled = true,
            )

        assertTrue(settings.isFeatureEnabled(EnhancementFeature.SKIP_INSTALLER_SCAN))
        assertFalse(settings.isFeatureEnabled(EnhancementFeature.STATUS_BAR_SECONDS))
    }

    @Test
    fun `network speed refresh switch is enabled by its flag`() {
        val settings = EnhancementSettings(networkSpeedRefresh1sEnabled = true)

        assertTrue(settings.isFeatureEnabled(EnhancementFeature.NETWORK_SPEED_REFRESH_1S))
    }

    @Test
    fun `remove vpn network warning switch is enabled by its flag`() {
        val settings = EnhancementSettings(removeVpnNetworkWarningEnabled = true)

        assertTrue(settings.isFeatureEnabled(EnhancementFeature.REMOVE_VPN_NETWORK_WARNING))
    }

    @Test
    fun `disable three finger ai memory switch is enabled by its flag`() {
        val settings = EnhancementSettings(disableThreeFingerAiMemoryEnabled = true)

        assertTrue(
            settings.isFeatureEnabled(EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY),
        )
    }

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
        assertFalse(settings.statusBarSecondsEnabled)
        assertFalse(settings.isFeatureEnabled(EnhancementFeature.DARK_SPLASH))
        assertFalse(settings.isFeatureEnabled(EnhancementFeature.ICON_STYLE))
    }
}
