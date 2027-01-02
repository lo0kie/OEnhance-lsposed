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
                EnhancementFeature.STATUS_BAR_ICON_SORT to
                    EnhancementSettings(statusBarIconSortEnabled = true),
                EnhancementFeature.HIDE_STATUS_BAR_CARRIER to
                    EnhancementSettings(hideStatusBarCarrierEnabled = true),
                EnhancementFeature.HIDE_DATA_ACTIVITY_INDICATOR to
                    EnhancementSettings(hideDataActivityIndicatorEnabled = true),
                EnhancementFeature.HIDE_DESKTOP_TEXT to
                    EnhancementSettings(hideDesktopTextEnabled = true),
                EnhancementFeature.HIDE_DESKTOP_APPS to
                    EnhancementSettings(hideDesktopAppsEnabled = true),
                EnhancementFeature.HIDE_SELECTED_NOTIFICATIONS to
                    EnhancementSettings(hideSelectedNotificationsEnabled = true),
                EnhancementFeature.NOTIFICATION_CENTER_DATE_FORMAT to
                    EnhancementSettings(notificationCenterDateFormatEnabled = true),
                EnhancementFeature.REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT to
                    EnhancementSettings(
                        removeScreenRecognitionPrivacyLimitEnabled = true,
                    ),
                EnhancementFeature.HIDE_DEVELOPER_MODE to
                    EnhancementSettings(hideDeveloperModeEnabled = true),
                EnhancementFeature.REMOVE_COUNTDOWN to
                    EnhancementSettings(removeCountdownEnabled = true),
                EnhancementFeature.FILE_PICKER_DEFAULT_FILES to
                    EnhancementSettings(filePickerDefaultFilesEnabled = true),
                EnhancementFeature.HIDE_BATTERY_CHARGING_ICON to
                    EnhancementSettings(hideBatteryChargingIconEnabled = true),
                EnhancementFeature.SKIP_INSTALLER_SCAN to
                    EnhancementSettings(skipInstallerScanEnabled = true),
                EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION to
                    EnhancementSettings(
                        removeInstallerDowngradeRestrictionEnabled = true,
                    ),
                EnhancementFeature.NETWORK_SPEED_REFRESH_1S to
                    EnhancementSettings(networkSpeedRefresh1sEnabled = true),
                EnhancementFeature.FLUID_CLOUD_AUTO_HIDE to
                    EnhancementSettings(fluidCloudAutoHideEnabled = true),
                EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER to
                    EnhancementSettings(removeHearingSafetyReminderEnabled = true),
                EnhancementFeature.REMOVE_VPN_NETWORK_WARNING to
                    EnhancementSettings(removeVpnNetworkWarningEnabled = true),
                EnhancementFeature.VPN_TETHERING to
                    EnhancementSettings(vpnTetheringEnabled = true),
                EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY to
                    EnhancementSettings(disableThreeFingerAiMemoryEnabled = true),
                EnhancementFeature.REMOVE_APP_CLONE_LIMIT to
                    EnhancementSettings(removeAppCloneLimitEnabled = true),
                EnhancementFeature.ALLOW_ALL_APPS_CLONE to
                    EnhancementSettings(allowAllAppsCloneEnabled = true),
                EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW to
                    EnhancementSettings(allowAllAppsFloatingWindowEnabled = true),
                EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN to
                    EnhancementSettings(allowAllAppsSplitScreenEnabled = true),
                EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN to
                    EnhancementSettings(removeRecentSplitScreenEnabled = true),
                EnhancementFeature.SHOW_RECENT_MEMORY_INFO to
                    EnhancementSettings(showRecentMemoryInfoEnabled = true),
                EnhancementFeature.RECENT_APP_ICON_DETAILS to
                    EnhancementSettings(recentAppIconDetailsEnabled = true),
                EnhancementFeature.ALLOW_SCREEN_CAPTURE to
                    EnhancementSettings(allowScreenCaptureEnabled = true),
                EnhancementFeature.FORCE_DARK_ALL_APPS to
                    EnhancementSettings(forceDarkAllAppsEnabled = true),
                EnhancementFeature.DARK_SPLASH to
                    EnhancementSettings(darkSplashEnabled = true),
                EnhancementFeature.XIAOBU_MATERIAL to
                    EnhancementSettings(xiaobuMaterialEnabled = true),
            )

        enabledCases.forEach { (feature, settings) ->
            assertTrue(settings.isFeatureEnabled(feature))
            assertFalse(EnhancementSettings().isFeatureEnabled(feature))
            assertTrue(
                EnhancementSettings().withFeatureEnabled(feature, true)
                    .isFeatureEnabled(feature),
            )
        }
    }

    @Test
    fun `hide carrier locations are saved independently`() {
        val settings =
            EnhancementSettings().withHideCarrierSurfaces(
                setOf(HideCarrierSurface.CONTROL_CENTER),
            )

        assertFalse(
            settings.isHideCarrierSurfaceEnabled(
                HideCarrierSurface.NOTIFICATION_CENTER,
            ),
        )
        assertTrue(
            settings.isHideCarrierSurfaceEnabled(
                HideCarrierSurface.CONTROL_CENTER,
            ),
        )
        assertFalse(
            settings.isHideCarrierSurfaceEnabled(HideCarrierSurface.LOCKSCREEN),
        )
    }

    @Test
    fun `remove countdown targets enable feature only when selected`() {
        val empty = EnhancementSettings().withRemoveCountdownTargets(emptySet())
        assertFalse(empty.removeCountdownEnabled)
        assertFalse(
            empty.isRemoveCountdownTargetEnabled(
                RemoveCountdownTarget.GALLERY_RECYCLE_DELETE,
            ),
        )

        val gallery =
            EnhancementSettings().withRemoveCountdownTargets(
                setOf(RemoveCountdownTarget.GALLERY_RECYCLE_DELETE),
            )
        assertTrue(gallery.removeCountdownEnabled)
        assertTrue(
            gallery.isRemoveCountdownTargetEnabled(
                RemoveCountdownTarget.GALLERY_RECYCLE_DELETE,
            ),
        )
        assertFalse(
            gallery.isRemoveCountdownTargetEnabled(
                RemoveCountdownTarget.PHONE_MANAGER_ALLOWLIST,
            ),
        )

        val phoneManager =
            EnhancementSettings().withRemoveCountdownTargets(
                setOf(RemoveCountdownTarget.PHONE_MANAGER_ALLOWLIST),
            )
        assertTrue(phoneManager.removeCountdownEnabled)
        assertTrue(
            phoneManager.isRemoveCountdownTargetEnabled(
                RemoveCountdownTarget.PHONE_MANAGER_ALLOWLIST,
            ),
        )
        assertFalse(
            phoneManager.isRemoveCountdownTargetEnabled(
                RemoveCountdownTarget.GALLERY_RECYCLE_DELETE,
            ),
        )

        val both =
            EnhancementSettings().withRemoveCountdownTargets(
                setOf(
                    RemoveCountdownTarget.GALLERY_RECYCLE_DELETE,
                    RemoveCountdownTarget.PHONE_MANAGER_ALLOWLIST,
                ),
            )
        assertTrue(both.removeCountdownEnabled)
        RemoveCountdownTarget.entries.forEach { target ->
            assertTrue(both.isRemoveCountdownTargetEnabled(target))
        }
    }

    @Test
    fun `data activity indicator targets enable feature only when selected`() {
        val empty =
            EnhancementSettings().withHideDataActivityIndicatorTargets(
                emptySet(),
            )
        assertFalse(empty.hideDataActivityIndicatorEnabled)
        DataActivityIndicatorTarget.entries.forEach { target ->
            assertFalse(empty.isDataActivityIndicatorTargetEnabled(target))
        }

        val wifi =
            EnhancementSettings().withHideDataActivityIndicatorTargets(
                setOf(DataActivityIndicatorTarget.WIFI),
            )
        assertTrue(wifi.hideDataActivityIndicatorEnabled)
        assertTrue(
            wifi.isDataActivityIndicatorTargetEnabled(
                DataActivityIndicatorTarget.WIFI,
            ),
        )
        assertFalse(
            wifi.isDataActivityIndicatorTargetEnabled(
                DataActivityIndicatorTarget.BLUETOOTH,
            ),
        )
        assertFalse(
            wifi.isDataActivityIndicatorTargetEnabled(
                DataActivityIndicatorTarget.MOBILE_DATA,
            ),
        )

        val all =
            EnhancementSettings().withHideDataActivityIndicatorTargets(
                DataActivityIndicatorTarget.entries.toSet(),
            )
        assertTrue(all.hideDataActivityIndicatorEnabled)
        DataActivityIndicatorTarget.entries.forEach { target ->
            assertTrue(all.isDataActivityIndicatorTargetEnabled(target))
        }
    }

    @Test
    fun `hide notification targets enable feature only when selected`() {
        val empty = EnhancementSettings().withHideNotificationTargets(emptySet())
        assertFalse(empty.hideSelectedNotificationsEnabled)
        HideNotificationTarget.entries.forEach { target ->
            assertFalse(empty.isHideNotificationTargetEnabled(target))
        }

        val dnd =
            EnhancementSettings().withHideNotificationTargets(
                setOf(HideNotificationTarget.DND_ENABLED),
            )
        assertTrue(dnd.hideSelectedNotificationsEnabled)
        assertTrue(
            dnd.isHideNotificationTargetEnabled(
                HideNotificationTarget.DND_ENABLED,
            ),
        )
        assertFalse(
            dnd.isHideNotificationTargetEnabled(
                HideNotificationTarget.DEVELOPER_OPTIONS_ENABLED,
            ),
        )

        val developerOptions =
            EnhancementSettings().withHideNotificationTargets(
                setOf(HideNotificationTarget.DEVELOPER_OPTIONS_ENABLED),
            )
        assertTrue(developerOptions.hideSelectedNotificationsEnabled)
        assertTrue(
            developerOptions.isHideNotificationTargetEnabled(
                HideNotificationTarget.DEVELOPER_OPTIONS_ENABLED,
            ),
        )
        assertFalse(
            developerOptions.isHideNotificationTargetEnabled(
                HideNotificationTarget.DND_ENABLED,
            ),
        )
    }

    @Test
    fun `charge complete notification target enables feature only when selected`() {
        val chargeComplete =
            EnhancementSettings().withHideNotificationTargets(
                setOf(HideNotificationTarget.CHARGE_COMPLETE),
            )
        assertTrue(chargeComplete.hideSelectedNotificationsEnabled)
        assertTrue(
            chargeComplete.isHideNotificationTargetEnabled(
                HideNotificationTarget.CHARGE_COMPLETE,
            ),
        )
        assertFalse(
            chargeComplete.isHideNotificationTargetEnabled(
                HideNotificationTarget.DND_ENABLED,
            ),
        )
        assertFalse(
            chargeComplete.isHideNotificationTargetEnabled(
                HideNotificationTarget.DEVELOPER_OPTIONS_ENABLED,
            ),
        )
    }

    @Test
    fun `xiaobu font weight normalizes to hundreds and defaults to regular`() {
        assertEquals(400, EnhancementSettings().xiaobuFontWeight)
        assertEquals(100, normalizeXiaobuFontWeight(50))
        assertEquals(900, normalizeXiaobuFontWeight(1200))
        assertEquals(500, normalizeXiaobuFontWeight(460))
        assertEquals(600, normalizeXiaobuFontWeight(550))
    }

    @Test
    fun `network speed refresh interval defaults to one second and steps by 100`() {
        assertEquals(1000, EnhancementSettings().networkSpeedRefreshIntervalMs)
        assertEquals(500, normalizeNetworkSpeedRefreshIntervalMs(100))
        assertEquals(500, normalizeNetworkSpeedRefreshIntervalMs(500))
        assertEquals(600, normalizeNetworkSpeedRefreshIntervalMs(550))
        assertEquals(1300, normalizeNetworkSpeedRefreshIntervalMs(1250))
        assertEquals(5000, normalizeNetworkSpeedRefreshIntervalMs(5000))
        assertEquals(5000, normalizeNetworkSpeedRefreshIntervalMs(9999))
        assertEquals(
            1400,
            EnhancementSettings(networkSpeedRefreshIntervalMs = 1430)
                .normalized()
                .networkSpeedRefreshIntervalMs,
        )
    }

    @Test
    fun `fluid cloud auto hide seconds defaults to five and clamps to range`() {
        assertEquals(5, EnhancementSettings().fluidCloudAutoHideSeconds)
        assertEquals(5, normalizeFluidCloudAutoHideSeconds(0))
        assertEquals(5, normalizeFluidCloudAutoHideSeconds(1))
        assertEquals(12, normalizeFluidCloudAutoHideSeconds(12))
        assertEquals(30, normalizeFluidCloudAutoHideSeconds(30))
        assertEquals(30, normalizeFluidCloudAutoHideSeconds(999))
        assertEquals(
            30,
            EnhancementSettings(fluidCloudAutoHideSeconds = 30)
                .normalized()
                .fluidCloudAutoHideSeconds,
        )
    }

    @Test
    fun `notification center date format validates and falls back to default`() {
        assertEquals(
            DEFAULT_NOTIFICATION_CENTER_DATE_FORMAT,
            EnhancementSettings().notificationCenterDateFormat,
        )
        assertTrue(isValidNotificationCenterDateFormat("M月d日 EEE"))
        assertTrue(isValidNotificationCenterDateFormat("yyyy-MM-dd EEE"))
        assertFalse(isValidNotificationCenterDateFormat(""))
        assertFalse(isValidNotificationCenterDateFormat("   "))
        assertFalse(isValidNotificationCenterDateFormat("M月d日 'EEE"))
        assertFalse(isValidNotificationCenterDateFormat("a".repeat(33)))
        assertFalse(isValidNotificationCenterDateFormat("M月d日\nEEE"))
        assertEquals(
            "yyyy年M月d日 EEE",
            normalizeNotificationCenterDateFormat("  yyyy年M月d日 EEE  "),
        )
        assertEquals(
            DEFAULT_NOTIFICATION_CENTER_DATE_FORMAT,
            normalizeNotificationCenterDateFormat("not-a-valid-pattern-".repeat(2)),
        )
        assertEquals(
            DEFAULT_NOTIFICATION_CENTER_DATE_FORMAT,
            EnhancementSettings(notificationCenterDateFormat = "'")
                .normalized()
                .notificationCenterDateFormat,
        )
        assertEquals(
            "1月1日 周五",
            formatNotificationCenterDate(
                pattern = "M月d日 EEE",
                dateTime =
                    java.time.ZonedDateTime.of(
                        2027,
                        1,
                        1,
                        12,
                        0,
                        0,
                        0,
                        java.time.ZoneId.systemDefault(),
                    ),
                locale = java.util.Locale.CHINA,
            ),
        )
        assertEquals(null, formatNotificationCenterDate("M月d日 'EEE"))
    }

    @Test
    fun `empty hide carrier locations turn off the feature`() {
        val enabled =
            EnhancementSettings()
                .withHideCarrierSurfaces(setOf(HideCarrierSurface.CONTROL_CENTER))
                .withFeatureEnabled(EnhancementFeature.HIDE_STATUS_BAR_CARRIER, true)
        val cleared = enabled.withHideCarrierSurfaces(emptySet())

        assertTrue(enabled.isFeatureEnabled(EnhancementFeature.HIDE_STATUS_BAR_CARRIER))
        assertFalse(cleared.isFeatureEnabled(EnhancementFeature.HIDE_STATUS_BAR_CARRIER))
        HideCarrierSurface.entries.forEach { surface ->
            assertFalse(cleared.isHideCarrierSurfaceEnabled(surface))
        }
    }

    @Test
    fun `hide desktop apps selections are saved independently and fixed to selected mode`() {
        val primary = AppSelection("com.example.app")
        val clone = AppSelection("com.example.app", 999)
        val settings =
            EnhancementSettings()
                .withFeatureEnabled(EnhancementFeature.HIDE_DESKTOP_APPS, true)
                .withAppSelections(
                    AppSelectionKey.HIDE_DESKTOP_APPS,
                    setOf(primary, clone),
                )

        assertTrue(settings.isFeatureEnabled(EnhancementFeature.HIDE_DESKTOP_APPS))
        assertEquals(
            setOf(primary, clone),
            settings.appSelections(AppSelectionKey.HIDE_DESKTOP_APPS),
        )
        assertTrue(settings.isAppSelected(AppSelectionKey.HIDE_DESKTOP_APPS, clone))
        assertFalse(settings.isAppSelected(AppSelectionKey.HIDE_DESKTOP_APPS, "com.other.app"))
        assertEquals(
            AppSelectionMode.SELECTED_APPS,
            settings.selectionMode(AppSelectionKey.HIDE_DESKTOP_APPS),
        )
        assertEquals(
            AppSelectionMode.SELECTED_APPS,
            settings.withSelectionMode(
                AppSelectionKey.HIDE_DESKTOP_APPS,
                AppSelectionMode.ALL_APPS,
            ).selectionMode(AppSelectionKey.HIDE_DESKTOP_APPS),
        )
    }

    @Test
    fun `hide desktop text targets are saved independently`() {
        val settings =
            EnhancementSettings().withHideDesktopTextTargets(
                setOf(
                    HideDesktopTextTarget.FOLDER,
                    HideDesktopTextTarget.WIDGET,
                ),
            )

        assertTrue(settings.isFeatureEnabled(EnhancementFeature.HIDE_DESKTOP_TEXT))
        assertTrue(settings.isHideDesktopTextTargetEnabled(HideDesktopTextTarget.FOLDER))
        assertTrue(settings.isHideDesktopTextTargetEnabled(HideDesktopTextTarget.WIDGET))
        assertFalse(settings.isHideDesktopTextTargetEnabled(HideDesktopTextTarget.APP))
        assertFalse(
            settings.isHideDesktopTextTargetEnabled(HideDesktopTextTarget.FOLDER_APP),
        )
        val cleared = settings.withHideDesktopTextTargets(emptySet())
        assertFalse(cleared.isFeatureEnabled(EnhancementFeature.HIDE_DESKTOP_TEXT))
        HideDesktopTextTarget.entries.forEach { target ->
            assertFalse(cleared.isHideDesktopTextTargetEnabled(target))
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
    fun `app selection lists stay isolated per key and user`() {
        val primary = AppSelection("com.example.app")
        val clone = AppSelection("com.example.app", 999)
        val settings =
            EnhancementSettings()
                .withAppSelections(
                    AppSelectionKey.DARK_SPLASH_EXCLUDED_APPS,
                    setOf(primary),
                ).withAppSelections(
                    AppSelectionKey.ALLOW_ALL_APPS_FLOATING_WINDOW,
                    setOf(clone),
                ).withAppSelections(
                    AppSelectionKey.ALLOW_ALL_APPS_SPLIT_SCREEN,
                    setOf(primary),
                )

        assertEquals(
            setOf(primary),
            settings.appSelections(AppSelectionKey.DARK_SPLASH_EXCLUDED_APPS),
        )
        assertEquals(
            setOf(clone),
            settings.appSelections(AppSelectionKey.ALLOW_ALL_APPS_FLOATING_WINDOW),
        )
        assertEquals(
            setOf(primary),
            settings.appSelections(AppSelectionKey.ALLOW_ALL_APPS_SPLIT_SCREEN),
        )
        assertTrue(
            settings.isAppSelected(
                AppSelectionKey.ALLOW_ALL_APPS_FLOATING_WINDOW,
                clone,
            ),
        )
        assertFalse(
            settings.isAppSelected(
                AppSelectionKey.ALLOW_ALL_APPS_FLOATING_WINDOW,
                primary,
            ),
        )
    }

    @Test
    fun `selection mode is independent per feature`() {
        val settings =
            EnhancementSettings()
                .withSelectionMode(
                    AppSelectionKey.DARK_SPLASH_APPS,
                    AppSelectionMode.SELECTED_APPS,
                ).withSelectionMode(
                    AppSelectionKey.ALLOW_ALL_APPS_SPLIT_SCREEN,
                    AppSelectionMode.SELECTED_APPS,
                )

        assertEquals(
            AppSelectionMode.SELECTED_APPS,
            settings.selectionMode(AppSelectionKey.DARK_SPLASH_APPS),
        )
        assertEquals(
            AppSelectionMode.ALL_APPS,
            settings.selectionMode(AppSelectionKey.ALLOW_ALL_APPS_FLOATING_WINDOW),
        )
        assertEquals(
            AppSelectionMode.SELECTED_APPS,
            settings.selectionMode(AppSelectionKey.ALLOW_ALL_APPS_SPLIT_SCREEN),
        )
    }

    @Test
    fun `isAppSelected without userId matches cloned selection`() {
        val clone = AppSelection("com.example.app", 999)
        val settings =
            EnhancementSettings().withAppSelections(
                AppSelectionKey.ALLOW_ALL_APPS_SPLIT_SCREEN,
                setOf(clone),
            )

        assertTrue(
            settings.isAppSelected(
                AppSelectionKey.ALLOW_ALL_APPS_SPLIT_SCREEN,
                "com.example.app",
                null,
            ),
        )
        assertTrue(
            settings.isAppSelected(
                AppSelectionKey.ALLOW_ALL_APPS_SPLIT_SCREEN,
                "com.example.app",
                999,
            ),
        )
        assertFalse(
            settings.isAppSelected(
                AppSelectionKey.ALLOW_ALL_APPS_SPLIT_SCREEN,
                "com.example.app",
                0,
            ),
        )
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
    fun `vpn tethering switch is enabled by its flag`() {
        val settings = EnhancementSettings(vpnTetheringEnabled = true)

        assertTrue(settings.isFeatureEnabled(EnhancementFeature.VPN_TETHERING))
    }

    @Test
    fun `network speed refresh switch is enabled by its flag`() {
        val settings = EnhancementSettings(networkSpeedRefresh1sEnabled = true)

        assertTrue(settings.isFeatureEnabled(EnhancementFeature.NETWORK_SPEED_REFRESH_1S))
    }

    @Test
    fun `fluid cloud auto hide switch is enabled by its flag`() {
        val settings = EnhancementSettings(fluidCloudAutoHideEnabled = true)

        assertTrue(settings.isFeatureEnabled(EnhancementFeature.FLUID_CLOUD_AUTO_HIDE))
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
    fun `remove app clone limit switch is enabled by its flag`() {
        val settings = EnhancementSettings(removeAppCloneLimitEnabled = true)

        assertTrue(settings.isFeatureEnabled(EnhancementFeature.REMOVE_APP_CLONE_LIMIT))
        assertFalse(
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
        val appDetails = EnhancementSettings(recentAppIconDetailsEnabled = true)

        assertTrue(split.isFeatureEnabled(EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN))
        assertFalse(split.isFeatureEnabled(EnhancementFeature.SHOW_RECENT_MEMORY_INFO))
        assertTrue(memory.isFeatureEnabled(EnhancementFeature.SHOW_RECENT_MEMORY_INFO))
        assertFalse(memory.isFeatureEnabled(EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN))
        assertTrue(
            appDetails.isFeatureEnabled(EnhancementFeature.RECENT_APP_ICON_DETAILS),
        )
        assertFalse(
            appDetails.isFeatureEnabled(EnhancementFeature.SHOW_RECENT_MEMORY_INFO),
        )
    }

    @Test
    fun `core patch options stay independent and default off`() {
        val settings =
            EnhancementSettings(
                corePatchEnabled = true,
                corePatchOptions = setOf(CorePatchOption.ALLOW_DOWNGRADE),
            )

        assertTrue(settings.isCorePatchEnabled(CorePatchOption.ALLOW_DOWNGRADE))
        assertFalse(
            settings.isCorePatchEnabled(
                CorePatchOption.BYPASS_SIGNATURE_VERIFICATION,
            ),
        )
        assertFalse(
            EnhancementSettings().isCorePatchEnabled(CorePatchOption.ALLOW_DOWNGRADE),
        )
        assertFalse(
            settings.copy(corePatchEnabled = false)
                .isCorePatchEnabled(CorePatchOption.ALLOW_DOWNGRADE),
        )
        assertTrue(
            settings.copy(corePatchEnabled = false)
                .isCorePatchOptionSelected(CorePatchOption.ALLOW_DOWNGRADE),
        )
        assertFalse(
            settings.isFeatureEnabled(EnhancementFeature.ALLOW_SCREEN_CAPTURE),
        )
    }

    @Test
    fun `core patch options use distinct persisted keys`() {
        val keys = CorePatchOption.entries.map(CorePatchOption::preferenceKey)

        assertEquals(11, CorePatchOption.entries.size)
        assertEquals(keys.size, keys.distinct().size)
        assertTrue(keys.all(String::isNotBlank))
    }

    @Test
    fun `core patch dependency is enforced in both directions`() {
        val blocked =
            EnhancementSettings()
                .withCorePatchOption(
                    CorePatchOption.BYPASS_SHARED_USER,
                    true,
                )
        assertFalse(
            blocked.isCorePatchOptionSelected(CorePatchOption.BYPASS_SHARED_USER),
        )

        val enabled =
            EnhancementSettings()
                .withCorePatchOption(
                    CorePatchOption.ALLOW_SIGNATURE_MISMATCH,
                    true,
                )
                .withCorePatchOption(
                    CorePatchOption.BYPASS_SHARED_USER,
                    true,
                )
        assertTrue(
            enabled.isCorePatchOptionSelected(CorePatchOption.BYPASS_SHARED_USER),
        )

        val disabled =
            enabled.withCorePatchOption(
                CorePatchOption.ALLOW_SIGNATURE_MISMATCH,
                false,
            )
        assertFalse(
            disabled.isCorePatchOptionSelected(CorePatchOption.BYPASS_SHARED_USER),
        )
    }

    @Test
    fun `core patch master switch gates options without losing selections`() {
        val enabled =
            EnhancementSettings()
                .withFeatureEnabled(EnhancementFeature.CORE_PATCH, true)
                .withCorePatchOption(CorePatchOption.ALLOW_DOWNGRADE, true)
        assertTrue(enabled.corePatchEnabled)
        assertTrue(enabled.isCorePatchEnabled(CorePatchOption.ALLOW_DOWNGRADE))

        val disabled = enabled.withFeatureEnabled(EnhancementFeature.CORE_PATCH, false)
        assertFalse(disabled.corePatchEnabled)
        assertFalse(disabled.isFeatureEnabled(EnhancementFeature.CORE_PATCH))
        assertFalse(disabled.isCorePatchEnabled(CorePatchOption.ALLOW_DOWNGRADE))
        assertTrue(disabled.isCorePatchOptionSelected(CorePatchOption.ALLOW_DOWNGRADE))

        val restored = disabled.withFeatureEnabled(EnhancementFeature.CORE_PATCH, true)
        assertTrue(restored.isCorePatchEnabled(CorePatchOption.ALLOW_DOWNGRADE))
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
    fun `xiaobu style values snap to their configured steps`() {
        assertEquals(-1, normalizeXiaobuStyleOpacityPercent(-1))
        assertEquals(0, normalizeXiaobuStyleOpacityPercent(0))
        assertEquals(5, normalizeXiaobuStyleOpacityPercent(7))
        assertEquals(10, normalizeXiaobuStyleOpacityPercent(8))
        assertEquals(100, normalizeXiaobuStyleOpacityPercent(100))
        assertEquals(-1, normalizeXiaobuStyleOpacityPercent(101))

        assertEquals(-1, normalizeXiaobuStyleBlurRadiusPx(-2))
        assertEquals(0, normalizeXiaobuStyleBlurRadiusPx(0))
        assertEquals(140, normalizeXiaobuStyleBlurRadiusPx(144))
        assertEquals(150, normalizeXiaobuStyleBlurRadiusPx(145))
        assertEquals(300, normalizeXiaobuStyleBlurRadiusPx(300))
        assertEquals(-1, normalizeXiaobuStyleBlurRadiusPx(301))
    }

    @Test
    fun `appearance defaults stay independent from enhancement switches`() {
        val settings = EnhancementSettings()

        assertEquals(100, settings.uiScalePercent)
        assertEquals(100, settings.fontSizePercent)
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertEquals(AccentColor.SYSTEM, settings.accentColor)
        assertEquals(AppLanguageMode.SYSTEM, settings.language)
        assertFalse(settings.xiaobuMaterialEnabled)
        assertTrue(settings.xiaobuSmartCornersEnabled)
        assertTrue(settings.xiaobuCustomStyleEnabled)
        assertEquals(-1, settings.xiaobuStyleOpacityPercent)
        assertEquals(-1, settings.xiaobuStyleBlurRadiusPx)
        assertFalse(settings.statusBarSecondsEnabled)
        assertFalse(settings.darkSplashEnabled)
    }
}
