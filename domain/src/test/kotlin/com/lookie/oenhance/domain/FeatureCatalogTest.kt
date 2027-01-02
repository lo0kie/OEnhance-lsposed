package com.lookie.oenhance.domain

import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.FeatureAvailability
import com.lookie.oenhance.contract.FeatureDestination
import com.lookie.oenhance.contract.LsposedScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureCatalogTest {
    private val definitions = FeatureCatalog().all().associateBy { it.feature }

    @Test
    fun `declares switch and destination capabilities independently`() {
        val statusBarSeconds = requireNotNull(definitions[EnhancementFeature.STATUS_BAR_SECONDS])
        val corePatch = requireNotNull(definitions[EnhancementFeature.CORE_PATCH])

        assertTrue(statusBarSeconds.hasInlineSwitch)
        assertEquals(
            FeatureDestination.STATUS_BAR_TIME_DISPLAY,
            statusBarSeconds.destination,
        )
        assertTrue(corePatch.hasInlineSwitch)
        assertEquals(FeatureDestination.CORE_PATCH_PAGE, corePatch.destination)
        val xiaobuMaterial = definitions.getValue(EnhancementFeature.XIAOBU_MATERIAL)
        assertFalse(xiaobuMaterial.hasInlineSwitch)
        assertEquals(FeatureDestination.XIAOBU_MATERIAL_PAGE, xiaobuMaterial.destination)
    }

    @Test
    fun `maps settings-backed features to semantic destinations`() {
        assertEquals(
            FeatureDestination.THIRD_PARTY_DARK_MODE,
            definitions.getValue(EnhancementFeature.FORCE_DARK_ALL_APPS).destination,
        )
        assertNull(
            definitions.getValue(EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN).destination,
        )
        assertEquals(
            FeatureDestination.RECENT_TASK_MANAGEMENT,
            definitions.getValue(EnhancementFeature.SHOW_RECENT_MEMORY_INFO).destination,
        )
        assertNull(
            definitions.getValue(EnhancementFeature.ALLOW_SCREEN_CAPTURE).destination,
        )
        assertNull(
            definitions.getValue(EnhancementFeature.NETWORK_SPEED_REFRESH_1S).destination,
        )
    }

    @Test
    fun `ready features declare every required LSPosed scope`() {
        val expectedScopes =
            mapOf(
                EnhancementFeature.STATUS_BAR_SECONDS to
                    setOf(LsposedScope.SETTINGS, LsposedScope.SYSTEM_UI),
                EnhancementFeature.STATUS_BAR_ICON_SORT to
                    setOf(LsposedScope.SYSTEM_UI),
                EnhancementFeature.NETWORK_SPEED_REFRESH_1S to
                    setOf(LsposedScope.SYSTEM_UI),
                EnhancementFeature.FLUID_CLOUD_AUTO_HIDE to
                    setOf(LsposedScope.SYSTEM_UI),
                EnhancementFeature.HIDE_STATUS_BAR_CARRIER to
                    setOf(LsposedScope.SYSTEM_UI),
                EnhancementFeature.HIDE_DATA_ACTIVITY_INDICATOR to
                    setOf(LsposedScope.SYSTEM_UI),
                EnhancementFeature.HIDE_BATTERY_CHARGING_ICON to
                    setOf(LsposedScope.SYSTEM_UI),
                EnhancementFeature.HIDE_DESKTOP_TEXT to
                    setOf(LsposedScope.LAUNCHER),
                EnhancementFeature.HIDE_DESKTOP_APPS to
                    setOf(LsposedScope.LAUNCHER),
                EnhancementFeature.HIDE_SELECTED_NOTIFICATIONS to
                    setOf(LsposedScope.SYSTEM_UI),
                EnhancementFeature.NOTIFICATION_CENTER_DATE_FORMAT to
                    setOf(LsposedScope.SYSTEM_UI),
                EnhancementFeature.REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT to
                    setOf(LsposedScope.SCREEN_RECOGNITION),
                EnhancementFeature.HIDE_DEVELOPER_MODE to
                    setOf(LsposedScope.SYSTEM_FRAMEWORK),
                EnhancementFeature.FORCE_DARK_ALL_APPS to
                    setOf(LsposedScope.SYSTEM_FRAMEWORK, LsposedScope.SETTINGS),
                EnhancementFeature.CORE_PATCH to setOf(LsposedScope.SYSTEM_FRAMEWORK),
                EnhancementFeature.SKIP_INSTALLER_SCAN to
                    setOf(LsposedScope.PACKAGE_INSTALLER),
                EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION to
                    setOf(LsposedScope.PACKAGE_INSTALLER),
                EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW to
                    setOf(LsposedScope.SYSTEM_FRAMEWORK),
                EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN to
                    setOf(LsposedScope.SYSTEM_FRAMEWORK),
                EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN to
                    setOf(LsposedScope.LAUNCHER),
                EnhancementFeature.SHOW_RECENT_MEMORY_INFO to
                    setOf(LsposedScope.LAUNCHER),
                EnhancementFeature.RECENT_APP_ICON_DETAILS to
                    setOf(LsposedScope.LAUNCHER),
                EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER to
                    setOf(LsposedScope.SYSTEM_FRAMEWORK, LsposedScope.SYSTEM_UI),
                EnhancementFeature.REMOVE_COUNTDOWN to
                    setOf(LsposedScope.GALLERY, LsposedScope.PHONE_MANAGER),
                EnhancementFeature.FILE_PICKER_DEFAULT_FILES to
                    setOf(LsposedScope.FILE_MANAGER),
                EnhancementFeature.REMOVE_VPN_NETWORK_WARNING to
                    setOf(LsposedScope.SUBSYSTEM, LsposedScope.NETWORK_SERVICE),
                EnhancementFeature.VPN_TETHERING to
                    setOf(LsposedScope.TETHERING),
                EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY to
                    setOf(LsposedScope.SYSTEM_FRAMEWORK),
                EnhancementFeature.REMOVE_APP_CLONE_LIMIT to
                    setOf(LsposedScope.SYSTEM_FRAMEWORK),
                EnhancementFeature.ALLOW_ALL_APPS_CLONE to
                    setOf(LsposedScope.SYSTEM_FRAMEWORK),
                EnhancementFeature.ALLOW_SCREEN_CAPTURE to
                    setOf(
                        LsposedScope.SYSTEM_FRAMEWORK,
                        LsposedScope.SYSTEM_UI,
                        LsposedScope.SCREENSHOT,
                        LsposedScope.APP_PLATFORM,
                        LsposedScope.SCREEN_RECORDER,
                    ),
                EnhancementFeature.XIAOBU_MATERIAL to
                    setOf(LsposedScope.XIAOBU_KEYBOARD),
                EnhancementFeature.DARK_SPLASH to
                    setOf(LsposedScope.SYSTEM_UI),
                EnhancementFeature.DISABLE_APP_BRIGHTNESS to
                    setOf(LsposedScope.SYSTEM_FRAMEWORK),
            )
        assertEquals(
            expectedScopes,
            definitions.values
                .filter { definition ->
                    definition.availability == FeatureAvailability.READY
                }.associate { definition ->
                    definition.feature to definition.requiredScopes
                },
        )
        assertTrue(
            definitions.values
                .filter { definition ->
                    definition.availability == FeatureAvailability.READY
                }.all { definition -> definition.requiredScopes.isNotEmpty() },
        )
        assertEquals(
            LsposedScope.entries.toSet(),
            definitions.values.flatMap { definition -> definition.requiredScopes }.toSet(),
        )
        assertEquals(
            mapOf(
                EnhancementFeature.DARK_SPLASH to
                    com.lookie.oenhance.contract.FeatureDestination.DARK_SPLASH_EXCLUDED_APPS,
                EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW to
                    com.lookie.oenhance.contract.FeatureDestination.ALLOW_ALL_APPS_FLOATING_WINDOW_APPS,
                EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN to
                    com.lookie.oenhance.contract.FeatureDestination.ALLOW_ALL_APPS_SPLIT_SCREEN_APPS,
                EnhancementFeature.DISABLE_APP_BRIGHTNESS to
                    com.lookie.oenhance.contract.FeatureDestination.DISABLE_APP_BRIGHTNESS_APPS,
                EnhancementFeature.HIDE_DESKTOP_APPS to
                    FeatureDestination.HIDE_DESKTOP_APPS,
            ),
            listOf(
                EnhancementFeature.DARK_SPLASH,
                EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW,
                EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN,
                EnhancementFeature.DISABLE_APP_BRIGHTNESS,
                EnhancementFeature.HIDE_DESKTOP_APPS,
            ).associateWith { feature -> definitions.getValue(feature).destination },
        )
    }
}
