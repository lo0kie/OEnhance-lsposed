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
                EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION to
                    EnhancementSettings(
                        removeInstallerDowngradeRestrictionEnabled = true,
                    ),
                EnhancementFeature.NETWORK_SPEED_REFRESH_1S to
                    EnhancementSettings(networkSpeedRefresh1sEnabled = true),
                EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER to
                    EnhancementSettings(removeHearingSafetyReminderEnabled = true),
                EnhancementFeature.REMOVE_VPN_NETWORK_WARNING to
                    EnhancementSettings(removeVpnNetworkWarningEnabled = true),
                EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY to
                    EnhancementSettings(disableThreeFingerAiMemoryEnabled = true),
                EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW to
                    EnhancementSettings(allowAllAppsFloatingWindowEnabled = true),
                EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN to
                    EnhancementSettings(allowAllAppsSplitScreenEnabled = true),
                EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN to
                    EnhancementSettings(removeRecentSplitScreenEnabled = true),
                EnhancementFeature.SHOW_RECENT_MEMORY_INFO to
                    EnhancementSettings(showRecentMemoryInfoEnabled = true),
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
    fun `installer downgrade switch is independent from installer scan`() {
        val settings =
            EnhancementSettings(removeInstallerDowngradeRestrictionEnabled = true)

        assertTrue(
            settings.isFeatureEnabled(
                EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION,
            ),
        )
        assertFalse(settings.isFeatureEnabled(EnhancementFeature.SKIP_INSTALLER_SCAN))
    }

    @Test
    fun `remove vpn network warning switch is enabled by its flag`() {
        val settings = EnhancementSettings(removeVpnNetworkWarningEnabled = true)

        assertTrue(settings.isFeatureEnabled(EnhancementFeature.REMOVE_VPN_NETWORK_WARNING))
    }

    @Test
    fun `network speed refresh switch is enabled by its flag`() {
        val settings = EnhancementSettings(networkSpeedRefresh1sEnabled = true)

        assertTrue(settings.isFeatureEnabled(EnhancementFeature.NETWORK_SPEED_REFRESH_1S))
    }

    @Test
    fun `hearing safety switch is enabled by its flag`() {
        val settings = EnhancementSettings(removeHearingSafetyReminderEnabled = true)

        assertTrue(
            settings.isFeatureEnabled(EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER),
        )
        assertFalse(settings.isFeatureEnabled(EnhancementFeature.REMOVE_VPN_NETWORK_WARNING))
    }

    @Test
    fun `disable three finger ai memory switch is enabled by its flag`() {
        val settings = EnhancementSettings(disableThreeFingerAiMemoryEnabled = true)

        assertTrue(
            settings.isFeatureEnabled(EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY),
        )
    }

    @Test
    fun `allow all apps floating window switch is enabled by its flag`() {
        val settings = EnhancementSettings(allowAllAppsFloatingWindowEnabled = true)

        assertTrue(
            settings.isFeatureEnabled(EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW),
        )
        assertFalse(settings.isFeatureEnabled(EnhancementFeature.STATUS_BAR_SECONDS))
    }

    @Test
    fun `allow all apps split screen switch is enabled by its flag`() {
        val settings = EnhancementSettings(allowAllAppsSplitScreenEnabled = true)

        assertTrue(
            settings.isFeatureEnabled(EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN),
        )
        assertFalse(
            settings.isFeatureEnabled(EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW),
        )
    }

    @Test
    fun `recent tasks switches are enabled by their own flags`() {
        val split = EnhancementSettings(removeRecentSplitScreenEnabled = true)
        val memory = EnhancementSettings(showRecentMemoryInfoEnabled = true)

        assertTrue(split.isFeatureEnabled(EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN))
        assertFalse(split.isFeatureEnabled(EnhancementFeature.SHOW_RECENT_MEMORY_INFO))
        assertTrue(memory.isFeatureEnabled(EnhancementFeature.SHOW_RECENT_MEMORY_INFO))
        assertFalse(memory.isFeatureEnabled(EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN))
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
    fun `appearance defaults stay independent from enhancement switches`() {
        val settings = EnhancementSettings()

        assertEquals(100, settings.uiScalePercent)
        assertEquals(100, settings.fontSizePercent)
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertEquals(AccentColor.SYSTEM, settings.accentColor)
        assertEquals(AppLanguageMode.SYSTEM, settings.language)
        assertFalse(settings.statusBarSecondsEnabled)
    }
}
