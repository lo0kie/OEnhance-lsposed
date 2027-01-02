package com.lookie.oenhance.contract

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsCodecTest {
    @Test
    fun `legacy schemas ignore status bar switches`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 1),
                booleans =
                    mapOf(
                        KEY_STATUS_BAR_SECONDS_ENABLED to true,
                        KEY_STATUS_BAR_ICON_SORT_ENABLED to true,
                        KEY_SKIP_INSTALLER_SCAN_ENABLED to true,
                        KEY_ALLOW_SCREEN_CAPTURE_ENABLED to true,
                    ),
                strings =
                    mapOf(
                        KEY_STATUS_BAR_ICON_ORDER to "wifi|mobile",
                    ),
            )

        val decoded = SettingsCodec.decode(values)

        assertFalse(decoded.statusBarSecondsEnabled)
        assertFalse(decoded.statusBarIconSortEnabled)
        assertTrue(decoded.statusBarIconOrder.isEmpty())
        assertFalse(decoded.skipInstallerScanEnabled)
        assertTrue(decoded.allowScreenCaptureEnabled)
        assertEquals(CURRENT_SCHEMA_VERSION, decoded.schemaVersion)
    }

    @Test
    fun `schema 42 keeps vpn tethering disabled until its own schema`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 42),
                booleans = mapOf(KEY_VPN_TETHERING_ENABLED to true),
            )

        assertFalse(SettingsCodec.decode(values).vpnTetheringEnabled)
    }

    @Test
    fun `schema 43 keeps file picker default files disabled until its own schema`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 43),
                booleans = mapOf(KEY_FILE_PICKER_DEFAULT_FILES_ENABLED to true),
            )

        assertFalse(SettingsCodec.decode(values).filePickerDefaultFilesEnabled)
    }

    @Test
    fun `schema 44 keeps hide selected notifications disabled until its own schema`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 44),
                booleans =
                    mapOf(
                        KEY_HIDE_SELECTED_NOTIFICATIONS_ENABLED to true,
                        KEY_HIDE_NOTIFICATION_DND_ENABLED to true,
                    ),
            )

        val decoded = SettingsCodec.decode(values)
        assertFalse(decoded.hideSelectedNotificationsEnabled)
        assertFalse(decoded.hideNotificationDndEnabled)
        assertFalse(decoded.hideNotificationDeveloperOptionsEnabled)
        assertFalse(decoded.hideNotificationChargeCompleteEnabled)
    }

    @Test
    fun `schema 45 keeps developer options notification disabled until schema 46`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 45),
                booleans =
                    mapOf(
                        KEY_HIDE_SELECTED_NOTIFICATIONS_ENABLED to true,
                        KEY_HIDE_NOTIFICATION_DND_ENABLED to true,
                        KEY_HIDE_NOTIFICATION_DEVELOPER_OPTIONS_ENABLED to true,
                        KEY_HIDE_NOTIFICATION_CHARGE_COMPLETE_ENABLED to true,
                    ),
            )

        val decoded = SettingsCodec.decode(values)
        assertTrue(decoded.hideSelectedNotificationsEnabled)
        assertTrue(decoded.hideNotificationDndEnabled)
        assertFalse(decoded.hideNotificationDeveloperOptionsEnabled)
        assertFalse(decoded.hideNotificationChargeCompleteEnabled)
    }

    @Test
    fun `schema 51 keeps charge complete notification disabled until schema 52`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 51),
                booleans =
                    mapOf(
                        KEY_HIDE_NOTIFICATION_CHARGE_COMPLETE_ENABLED to true,
                    ),
            )

        assertFalse(
            SettingsCodec.decode(values).hideNotificationChargeCompleteEnabled,
        )
    }

    @Test
    fun `schema 52 restores charge complete notification`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 52),
                booleans =
                    mapOf(
                        KEY_HIDE_NOTIFICATION_CHARGE_COMPLETE_ENABLED to true,
                    ),
            )

        assertTrue(
            SettingsCodec.decode(values).hideNotificationChargeCompleteEnabled,
        )
    }

    @Test
    fun `schema 52 keeps notification center date format disabled until schema 53`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 52),
                booleans =
                    mapOf(
                        KEY_NOTIFICATION_CENTER_DATE_FORMAT_ENABLED to true,
                    ),
                strings =
                    mapOf(
                        KEY_NOTIFICATION_CENTER_DATE_FORMAT to "yyyy-MM-dd EEE",
                    ),
            )

        val decoded = SettingsCodec.decode(values)
        assertFalse(decoded.notificationCenterDateFormatEnabled)
        assertEquals(
            DEFAULT_NOTIFICATION_CENTER_DATE_FORMAT,
            decoded.notificationCenterDateFormat,
        )
    }

    @Test
    fun `notification center date format round trips on current schema`() {
        val pattern = "yyyy年M月d日 EEE"
        val encoded =
            SettingsCodec.encode(
                EnhancementSettings(
                    notificationCenterDateFormatEnabled = true,
                    notificationCenterDateFormat = pattern,
                ),
            )
        val decoded =
            SettingsCodec.decode(
                TestSettingsSource(
                    booleans = encoded.booleans,
                    ints = encoded.ints,
                    longs = encoded.longs,
                    strings = encoded.strings,
                ),
            )
        assertTrue(decoded.notificationCenterDateFormatEnabled)
        assertEquals(pattern, decoded.notificationCenterDateFormat)
        val hookEncoded = SettingsCodec.encodeForHooks(decoded)
        assertEquals(
            pattern,
            hookEncoded.strings[KEY_NOTIFICATION_CENTER_DATE_FORMAT],
        )
        assertEquals(
            true,
            hookEncoded.booleans[KEY_NOTIFICATION_CENTER_DATE_FORMAT_ENABLED],
        )

        val invalidDecoded =
            SettingsCodec.decode(
                TestSettingsSource(
                    ints = mapOf(KEY_SCHEMA_VERSION to CURRENT_SCHEMA_VERSION),
                    strings = mapOf(KEY_NOTIFICATION_CENTER_DATE_FORMAT to "'"),
                ),
            )
        assertEquals(
            DEFAULT_NOTIFICATION_CENTER_DATE_FORMAT,
            invalidDecoded.notificationCenterDateFormat,
        )
    }

    @Test
    fun `schema 53 keeps allow all apps clone disabled until schema 54`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 53),
                booleans =
                    mapOf(
                        KEY_ALLOW_ALL_APPS_CLONE_ENABLED to true,
                    ),
            )

        assertFalse(SettingsCodec.decode(values).allowAllAppsCloneEnabled)
    }

    @Test
    fun `allow all apps clone round trips on schema 54`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 54),
                booleans =
                    mapOf(
                        KEY_ALLOW_ALL_APPS_CLONE_ENABLED to true,
                    ),
            )
        val decoded = SettingsCodec.decode(values)
        assertTrue(decoded.allowAllAppsCloneEnabled)

        val encoded = SettingsCodec.encode(EnhancementSettings(allowAllAppsCloneEnabled = true))
        assertEquals(true, encoded.booleans[KEY_ALLOW_ALL_APPS_CLONE_ENABLED])
        val hookEncoded = SettingsCodec.encodeForHooks(decoded)
        assertEquals(true, hookEncoded.booleans[KEY_ALLOW_ALL_APPS_CLONE_ENABLED])
    }

    @Test
    fun `schema 46 keeps hide developer mode disabled until schema 47`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 46),
                booleans = mapOf(KEY_HIDE_DEVELOPER_MODE_ENABLED to true),
            )

        val decoded = SettingsCodec.decode(values)
        assertFalse(decoded.hideDeveloperModeEnabled)
    }

    @Test
    fun `schema 47 restores hide developer mode`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 47),
                booleans = mapOf(KEY_HIDE_DEVELOPER_MODE_ENABLED to true),
            )

        val decoded = SettingsCodec.decode(values)
        assertTrue(decoded.hideDeveloperModeEnabled)
    }

    @Test
    fun `schema 47 keeps screen recognition privacy limit disabled until schema 48`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 47),
                booleans =
                    mapOf(
                        KEY_REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT_ENABLED to true,
                    ),
            )

        assertFalse(
            SettingsCodec.decode(values).removeScreenRecognitionPrivacyLimitEnabled,
        )
    }

    @Test
    fun `schema 48 restores screen recognition privacy limit`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 48),
                booleans =
                    mapOf(
                        KEY_REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT_ENABLED to true,
                    ),
            )

        assertTrue(
            SettingsCodec.decode(values).removeScreenRecognitionPrivacyLimitEnabled,
        )
    }

    @Test
    fun `schema 48 keeps phone manager allowlist countdown disabled until schema 49`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 48),
                booleans =
                    mapOf(
                        KEY_REMOVE_COUNTDOWN_PHONE_MANAGER_ALLOWLIST_ENABLED to true,
                    ),
            )

        assertFalse(
            SettingsCodec.decode(values).removeCountdownPhoneManagerAllowlistEnabled,
        )
    }

    @Test
    fun `schema 49 restores phone manager allowlist countdown`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 49),
                booleans =
                    mapOf(
                        KEY_REMOVE_COUNTDOWN_PHONE_MANAGER_ALLOWLIST_ENABLED to true,
                    ),
            )

        assertTrue(
            SettingsCodec.decode(values).removeCountdownPhoneManagerAllowlistEnabled,
        )
    }

    @Test
    fun `schema 49 keeps hide desktop apps disabled until schema 50`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 49),
                booleans = mapOf(KEY_HIDE_DESKTOP_APPS_ENABLED to true),
                strings = mapOf(KEY_HIDE_DESKTOP_APPS to "0:com.example.app"),
            )

        val decoded = SettingsCodec.decode(values)
        assertFalse(decoded.hideDesktopAppsEnabled)
        assertTrue(decoded.hideDesktopApps.isEmpty())
    }

    @Test
    fun `schema 50 restores hide desktop apps`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 50),
                booleans = mapOf(KEY_HIDE_DESKTOP_APPS_ENABLED to true),
                strings =
                    mapOf(
                        KEY_HIDE_DESKTOP_APPS to
                            "0:com.example.app|999:com.example.app",
                    ),
            )

        val decoded = SettingsCodec.decode(values)
        assertTrue(decoded.hideDesktopAppsEnabled)
        assertEquals(
            setOf(
                AppSelection("com.example.app"),
                AppSelection("com.example.app", 999),
            ),
            decoded.hideDesktopApps,
        )
    }

    @Test
    fun `schema 50 keeps data activity indicator disabled until schema 51`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 50),
                booleans =
                    mapOf(
                        KEY_HIDE_DATA_ACTIVITY_INDICATOR_ENABLED to true,
                        KEY_HIDE_DATA_ACTIVITY_WIFI_ENABLED to true,
                        KEY_HIDE_DATA_ACTIVITY_BLUETOOTH_ENABLED to true,
                        KEY_HIDE_DATA_ACTIVITY_MOBILE_DATA_ENABLED to true,
                    ),
            )

        val decoded = SettingsCodec.decode(values)
        assertFalse(decoded.hideDataActivityIndicatorEnabled)
        assertFalse(decoded.hideDataActivityWifiEnabled)
        assertFalse(decoded.hideDataActivityBluetoothEnabled)
        assertFalse(decoded.hideDataActivityMobileDataEnabled)
    }

    @Test
    fun `schema 51 restores data activity indicator`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 51),
                booleans =
                    mapOf(
                        KEY_HIDE_DATA_ACTIVITY_INDICATOR_ENABLED to true,
                        KEY_HIDE_DATA_ACTIVITY_WIFI_ENABLED to true,
                        KEY_HIDE_DATA_ACTIVITY_BLUETOOTH_ENABLED to true,
                        KEY_HIDE_DATA_ACTIVITY_MOBILE_DATA_ENABLED to true,
                    ),
            )

        val decoded = SettingsCodec.decode(values)
        assertTrue(decoded.hideDataActivityIndicatorEnabled)
        assertTrue(decoded.hideDataActivityWifiEnabled)
        assertTrue(decoded.hideDataActivityBluetoothEnabled)
        assertTrue(decoded.hideDataActivityMobileDataEnabled)
    }

    @Test
    fun `encoded settings round trip without losing normalized values`() {
        val original =
            EnhancementSettings(
                statusBarSecondsEnabled = true,
                statusBarIconSortEnabled = true,
                hideStatusBarCarrierEnabled = true,
                hideDataActivityIndicatorEnabled = true,
                hideDataActivityWifiEnabled = true,
                hideDataActivityBluetoothEnabled = true,
                hideDataActivityMobileDataEnabled = true,
                hideBatteryChargingIconEnabled = true,
                filePickerDefaultFilesEnabled = true,
                vpnTetheringEnabled = true,
                hideCarrierNotificationCenterEnabled = false,
                hideCarrierControlCenterEnabled = true,
                hideCarrierLockscreenEnabled = false,
                hideDesktopTextEnabled = true,
                hideDesktopTextAppEnabled = true,
                hideDesktopTextFolderEnabled = false,
                hideDesktopTextFolderAppEnabled = true,
                hideDesktopTextWidgetEnabled = false,
                hideDesktopAppsEnabled = true,
                hideDesktopApps =
                    setOf(
                        AppSelection("com.example.app"),
                        AppSelection("com.example.app", 999),
                    ),
                hideSelectedNotificationsEnabled = true,
                hideNotificationDndEnabled = true,
                hideNotificationDeveloperOptionsEnabled = true,
                hideNotificationChargeCompleteEnabled = true,
                removeScreenRecognitionPrivacyLimitEnabled = true,
                hideDeveloperModeEnabled = true,
                removeCountdownEnabled = true,
                removeCountdownGalleryRecycleDeleteEnabled = true,
                removeCountdownPhoneManagerAllowlistEnabled = true,
                removeAppCloneLimitEnabled = true,
                allowAllAppsCloneEnabled = true,
                statusBarIconOrder = listOf("wifi", "mobile", "battery"),
                statusBarIconHiddenSlots = setOf("battery"),
                statusBarIconOnlyVisibleEnabled = true,
                recentAppIconDetailsEnabled = true,
                allowScreenCaptureEnabled = true,
                darkSplashEnabled = true,
                corePatchOptions =
                    setOf(
                        CorePatchOption.ALLOW_SIGNATURE_MISMATCH,
                        CorePatchOption.USE_PREVIOUS_SIGNATURES,
                    ),
                xiaobuMaterialEnabled = true,
                xiaobuFontWeightMode = XiaobuFontWeightMode.KEYBOARD_ONLY,
                xiaobuFontWeight = 500,
                xiaobuStyleOpacityPercent = 137,
                xiaobuStyleBlurRadiusPx = 240,
                uiScalePercent = 137,
                fontSizePercent = 112,
                accentColor = AccentColor.GREEN,
                language = AppLanguageMode.ZH_CN,
                hideModuleFromRecentsEnabled = true,
                hideModuleLauncherIconEnabled = true,
                darkSplashExcludedApps =
                    setOf(
                        AppSelection("com.tencent.mm"),
                        AppSelection("com.tencent.mm", 999),
                    ),
                allowAllAppsFloatingWindowApps =
                    setOf(AppSelection("com.ss.android.ugc.aweme")),
                allowAllAppsSplitScreenApps =
                    setOf(
                        AppSelection("com.teslacoilsw.launcher"),
                        AppSelection("com.tencent.mobileqq", 999),
                    ),
                revision = 9,
            )

        val encoded = SettingsCodec.encode(original)
        val decoded =
            SettingsCodec.decode(
                TestSettingsSource(
                    booleans = encoded.booleans,
                    ints = encoded.ints,
                    longs = encoded.longs,
                    strings = encoded.strings,
                ),
            )

        assertEquals(original.normalized(), decoded)
        assertEquals(135, decoded.uiScalePercent)
        assertEquals(110, decoded.fontSizePercent)
        assertEquals(500, decoded.xiaobuFontWeight)
        assertEquals(
            setOf(
                AppSelection("com.tencent.mm"),
                AppSelection("com.tencent.mm", 999),
            ),
            decoded.darkSplashExcludedApps,
        )
        assertEquals(
            setOf(AppSelection("com.ss.android.ugc.aweme")),
            decoded.allowAllAppsFloatingWindowApps,
        )
        assertEquals(
            setOf(
                AppSelection("com.teslacoilsw.launcher"),
                AppSelection("com.tencent.mobileqq", 999),
            ),
            decoded.allowAllAppsSplitScreenApps,
        )
        assertEquals(
            setOf(
                AppSelection("com.example.app"),
                AppSelection("com.example.app", 999),
            ),
            decoded.hideDesktopApps,
        )
    }

    @Test
    fun `schema 26 ignores per app floating window and split screen lists`() {
        val decoded =
            SettingsCodec.decode(
                TestSettingsSource(
                    ints = mapOf(KEY_SCHEMA_VERSION to 26),
                    strings =
                        mapOf(
                            KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_APPS to "0:com.example.app",
                            KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_APPS to "0:com.example.app",
                        ),
                ),
            )

        assertTrue(decoded.allowAllAppsFloatingWindowApps.isEmpty())
        assertTrue(decoded.allowAllAppsSplitScreenApps.isEmpty())
    }

    @Test
    fun `carrier locations default to none selected`() {
        val fresh = SettingsCodec.decode(TestSettingsSource())
        assertFalse(fresh.hideStatusBarCarrierEnabled)
        assertFalse(fresh.hideCarrierNotificationCenterEnabled)
        assertFalse(fresh.hideCarrierControlCenterEnabled)
        assertFalse(fresh.hideCarrierLockscreenEnabled)

        val previousSchema =
            SettingsCodec.decode(
                TestSettingsSource(
                    ints = mapOf(KEY_SCHEMA_VERSION to 31),
                    booleans =
                        mapOf(
                            KEY_HIDE_STATUS_BAR_CARRIER_ENABLED to true,
                            KEY_HIDE_CARRIER_NOTIFICATION_CENTER_ENABLED to true,
                            KEY_HIDE_CARRIER_CONTROL_CENTER_ENABLED to true,
                            KEY_HIDE_CARRIER_LOCKSCREEN_ENABLED to true,
                        ),
                ),
            )
        assertFalse(previousSchema.hideStatusBarCarrierEnabled)
        assertFalse(previousSchema.hideCarrierNotificationCenterEnabled)
        assertFalse(previousSchema.hideCarrierControlCenterEnabled)
        assertFalse(previousSchema.hideCarrierLockscreenEnabled)
    }

    @Test
    fun `schema 28 ignores xiaobu font weight settings`() {
        val decoded =
            SettingsCodec.decode(
                TestSettingsSource(
                    ints = mapOf(KEY_SCHEMA_VERSION to 28),
                    booleans = mapOf(KEY_XIAOBU_FONT_WEIGHT_ENABLED to true),
                    strings = mapOf(KEY_XIAOBU_FONT_WEIGHT to "300"),
                ),
            )

        assertFalse(decoded.xiaobuFontWeightEnabled)
        assertEquals(XIAOBU_FONT_WEIGHT_DEFAULT, decoded.xiaobuFontWeight)
    }

    @Test
    fun `schema 33 migrates xiaobu font weight switch to candidates mode`() {
        val decoded =
            SettingsCodec.decode(
                TestSettingsSource(
                    ints = mapOf(KEY_SCHEMA_VERSION to 33),
                    booleans = mapOf(KEY_XIAOBU_FONT_WEIGHT_ENABLED to true),
                ),
            )

        assertEquals(
            XiaobuFontWeightMode.KEYBOARD_AND_CANDIDATES,
            decoded.xiaobuFontWeightMode,
        )
    }

    @Test
    fun `network speed refresh interval defaults for old schema and round trips on current`() {
        val previous =
            SettingsCodec.decode(
                TestSettingsSource(
                    ints =
                        mapOf(
                            KEY_SCHEMA_VERSION to 32,
                            KEY_NETWORK_SPEED_REFRESH_INTERVAL_MS to 2500,
                        ),
                ),
            )
        assertEquals(NETWORK_SPEED_REFRESH_INTERVAL_DEFAULT_MS, previous.networkSpeedRefreshIntervalMs)

        val encoded =
            SettingsCodec.encode(
                EnhancementSettings(
                    networkSpeedRefresh1sEnabled = true,
                    networkSpeedRefreshIntervalMs = 2400,
                ),
            )
        val decoded =
            SettingsCodec.decode(
                TestSettingsSource(
                    booleans = encoded.booleans,
                    ints = encoded.ints,
                    longs = encoded.longs,
                    strings = encoded.strings,
                ),
            )
        assertTrue(decoded.networkSpeedRefresh1sEnabled)
        assertEquals(2400, decoded.networkSpeedRefreshIntervalMs)
        assertEquals(
            2400,
            SettingsCodec.encodeForHooks(decoded)
                .ints[KEY_NETWORK_SPEED_REFRESH_INTERVAL_MS],
        )
    }

    @Test
    fun `fluid cloud auto hide defaults for old schema and round trips on current`() {
        val previous =
            SettingsCodec.decode(
                TestSettingsSource(
                    ints = mapOf(KEY_SCHEMA_VERSION to 39),
                    booleans = mapOf(KEY_FLUID_CLOUD_AUTO_HIDE_ENABLED to true),
                ),
            )
        assertFalse(previous.fluidCloudAutoHideEnabled)
        assertEquals(FLUID_CLOUD_AUTO_HIDE_SECONDS_DEFAULT, previous.fluidCloudAutoHideSeconds)

        val encoded =
            SettingsCodec.encode(
                EnhancementSettings(
                    fluidCloudAutoHideEnabled = true,
                    fluidCloudAutoHideSeconds = 17,
                ),
            )
        val decoded =
            SettingsCodec.decode(
                TestSettingsSource(
                    booleans = encoded.booleans,
                    ints = encoded.ints,
                    longs = encoded.longs,
                    strings = encoded.strings,
                ),
            )
        assertTrue(decoded.fluidCloudAutoHideEnabled)
        assertEquals(17, decoded.fluidCloudAutoHideSeconds)
        assertEquals(
            17,
            SettingsCodec.encodeForHooks(decoded)
                .ints[KEY_FLUID_CLOUD_AUTO_HIDE_SECONDS],
        )
    }

    @Test
    fun `verbose log defaults off for old schema and round trips on current`() {
        val previous =
            SettingsCodec.decode(
                TestSettingsSource(
                    ints = mapOf(KEY_SCHEMA_VERSION to 40),
                    booleans = mapOf(KEY_VERBOSE_LOG_ENABLED to true),
                ),
            )
        assertFalse(previous.verboseLogEnabled)

        val encoded =
            SettingsCodec.encode(
                EnhancementSettings(verboseLogEnabled = true),
            )
        val decoded =
            SettingsCodec.decode(
                TestSettingsSource(
                    booleans = encoded.booleans,
                    ints = encoded.ints,
                    longs = encoded.longs,
                    strings = encoded.strings,
                ),
            )
        assertTrue(decoded.verboseLogEnabled)
        assertEquals(
            true,
            SettingsCodec.encodeForHooks(decoded).booleans[KEY_VERBOSE_LOG_ENABLED],
        )
    }

    @Test
    fun `dependent core patch options are removed when their requirement is off`() {
        val settings =
            EnhancementSettings(
                corePatchOptions =
                    setOf(
                        CorePatchOption.USE_PREVIOUS_SIGNATURES,
                        CorePatchOption.BYPASS_SHARED_USER,
                    ),
            ).normalized()

        assertTrue(settings.corePatchOptions.isEmpty())
        assertEquals(
            settings,
            settings.withCorePatchOption(
                CorePatchOption.BYPASS_SHARED_USER,
                true,
            ),
        )
    }

    @Test
    fun `core patch defaults to minimal effective option`() {
        val defaults = EnhancementSettings()

        assertFalse(defaults.corePatchEnabled)
        assertEquals(
            setOf(CorePatchOption.ALLOW_DOWNGRADE),
            defaults.corePatchOptions,
        )
        assertTrue(
            defaults.copy(corePatchEnabled = true)
                .isCorePatchEnabled(CorePatchOption.ALLOW_DOWNGRADE),
        )
    }

    @Test
    fun `legacy empty core patch selection migrates to minimal default`() {
        val decoded =
            SettingsCodec.decode(
                TestSettingsSource(
                    ints = mapOf(KEY_SCHEMA_VERSION to 34),
                    booleans = mapOf(KEY_CORE_PATCH_ENABLED to true),
                ),
            )

        assertTrue(decoded.corePatchEnabled)
        assertEquals(
            setOf(CorePatchOption.ALLOW_DOWNGRADE),
            decoded.corePatchOptions,
        )
        assertTrue(
            decoded.isCorePatchEnabled(CorePatchOption.ALLOW_DOWNGRADE),
        )
    }

    @Test
    fun `explicit core patch selections are preserved during migration`() {
        val legacyWithSelection =
            SettingsCodec.decode(
                TestSettingsSource(
                    ints = mapOf(KEY_SCHEMA_VERSION to 34),
                    booleans =
                        mapOf(
                            CorePatchOption.BYPASS_MIN_SDK.preferenceKey to true,
                        ),
                ),
            )
        assertEquals(
            setOf(CorePatchOption.BYPASS_MIN_SDK),
            legacyWithSelection.corePatchOptions,
        )

        val explicitlyCleared =
            SettingsCodec.decode(
                TestSettingsSource(
                    ints = mapOf(KEY_SCHEMA_VERSION to CURRENT_SCHEMA_VERSION),
                ),
            )
        assertTrue(explicitlyCleared.corePatchOptions.isEmpty())
    }

    @Test
    fun `hook wire payload excludes module only appearance settings`() {
        val encoded =
            SettingsCodec.encodeForHooks(
                EnhancementSettings(
                    allowScreenCaptureEnabled = true,
                    xiaobuStyleOpacityPercent = 60,
                    uiScalePercent = 130,
                    themeMode = ThemeMode.DARK,
                ),
            )

        assertEquals(
            setOf(
                KEY_STATUS_BAR_ICON_ORDER,
                KEY_STATUS_BAR_ICON_HIDDEN,
                KEY_DARK_SPLASH_EXCLUDED_APPS,
                KEY_DARK_SPLASH_APPS,
                KEY_DARK_SPLASH_SELECTION_MODE,
                KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_SELECTION_MODE,
                KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_SELECTION_MODE,
                KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_APPS,
                KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_APPS,
                KEY_DISABLE_APP_BRIGHTNESS_SELECTION_MODE,
                KEY_DISABLE_APP_BRIGHTNESS_APPS,
                KEY_HIDE_DESKTOP_APPS,
                KEY_XIAOBU_FONT_WEIGHT_MODE,
                KEY_NOTIFICATION_CENTER_DATE_FORMAT,
            ),
            encoded.strings.keys,
        )
        assertFalse(KEY_UI_SCALE_PERCENT in encoded.ints)
        assertFalse(KEY_HIDE_MODULE_FROM_RECENTS_ENABLED in encoded.booleans)
        assertFalse(KEY_HIDE_MODULE_LAUNCHER_ICON_ENABLED in encoded.booleans)
        assertFalse(KEY_STATUS_BAR_ICON_ONLY_VISIBLE_ENABLED in encoded.booleans)
        assertTrue(KEY_XIAOBU_STYLE_OPACITY_PERCENT in encoded.ints)
        assertEquals(
            true,
            encoded.booleans[KEY_ALLOW_SCREEN_CAPTURE_ENABLED],
        )
        assertEquals(
            false,
            encoded.booleans[KEY_HIDE_CARRIER_NOTIFICATION_CENTER_ENABLED],
        )
        assertEquals(
            false,
            encoded.booleans[KEY_HIDE_CARRIER_CONTROL_CENTER_ENABLED],
        )
        assertEquals(
            false,
            encoded.booleans[KEY_HIDE_CARRIER_LOCKSCREEN_ENABLED],
        )
    }

    @Test
    fun `hook wire payload keeps status bar icon order`() {
        val order = listOf("wifi", "mobile", "battery")
        val encoded =
            SettingsCodec.encodeForHooks(
                EnhancementSettings(
                    statusBarIconSortEnabled = true,
                    statusBarIconOrder = order,
                ),
            )

        assertEquals(
            "wifi|mobile|battery",
            encoded.strings[KEY_STATUS_BAR_ICON_ORDER],
        )
        assertEquals(
            true,
            encoded.booleans[KEY_STATUS_BAR_ICON_SORT_ENABLED],
        )
    }

    @Test
    fun `wire protocol accepts legacy and current versions but rejects future versions`() {
        assertTrue(SettingsCodec.isSupportedWireVersion(0))
        assertTrue(
            SettingsCodec.isSupportedWireVersion(
                SettingsCodec.CURRENT_WIRE_SCHEMA_VERSION,
            ),
        )
        assertFalse(
            SettingsCodec.isSupportedWireVersion(
                SettingsCodec.CURRENT_WIRE_SCHEMA_VERSION + 1,
            ),
        )
    }

    private class TestSettingsSource(
        private val booleans: Map<String, Boolean> = emptyMap(),
        private val ints: Map<String, Int> = emptyMap(),
        private val longs: Map<String, Long> = emptyMap(),
        private val strings: Map<String, String?> = emptyMap(),
    ) : SettingsValueSource {
        override fun getBoolean(
            key: String,
            defaultValue: Boolean,
        ): Boolean = booleans[key] ?: defaultValue

        override fun getInt(
            key: String,
            defaultValue: Int,
        ): Int = ints[key] ?: defaultValue

        override fun getLong(
            key: String,
            defaultValue: Long,
        ): Long = longs[key] ?: defaultValue

        override fun getString(
            key: String,
            defaultValue: String?,
        ): String? = if (key in strings) strings[key] else defaultValue
    }
}
