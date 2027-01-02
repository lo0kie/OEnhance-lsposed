package com.lookie.oenhance.contract

internal fun decodeSettings(source: SettingsValueSource): EnhancementSettings {

    val storedVersion = source.getInt(KEY_SCHEMA_VERSION, 0)
    return EnhancementSettings(
        statusBarSecondsEnabled =
            storedVersion >= 2 &&
                source.getBoolean(KEY_STATUS_BAR_SECONDS_ENABLED, false),
        statusBarIconSortEnabled =
            storedVersion >= 20 &&
                source.getBoolean(KEY_STATUS_BAR_ICON_SORT_ENABLED, false),
        statusBarIconOrder =
            if (storedVersion >= 20) {
                source
                    .getString(KEY_STATUS_BAR_ICON_ORDER, null)
                    .orEmpty()
                    .split('|')
            } else {
                emptyList()
            },
        statusBarIconMovedSlots =
            if (storedVersion >= 21) {
                source
                    .getString(KEY_STATUS_BAR_ICON_MOVED, null)
                    .orEmpty()
                    .split('|')
                    .filter(String::isNotEmpty)
                    .toSet()
            } else {
                emptySet()
            },
        statusBarIconHiddenSlots =
            if (storedVersion >= 23) {
                source
                    .getString(KEY_STATUS_BAR_ICON_HIDDEN, null)
                    .orEmpty()
                    .split('|')
                    .filter(String::isNotEmpty)
                    .toSet()
            } else {
                emptySet()
            },
        statusBarIconOnlyVisibleEnabled =
            storedVersion >= 22 &&
                source.getBoolean(
                    KEY_STATUS_BAR_ICON_ONLY_VISIBLE_ENABLED,
                    false,
                ),
        hideStatusBarCarrierEnabled =
            storedVersion >= 32 &&
                source.getBoolean(
                    KEY_HIDE_STATUS_BAR_CARRIER_ENABLED,
                    false,
                ),
        hideCarrierNotificationCenterEnabled =
            if (storedVersion >= 32) {
                source.getBoolean(
                    KEY_HIDE_CARRIER_NOTIFICATION_CENTER_ENABLED,
                    false,
                )
            } else {
                false
            },
        hideCarrierControlCenterEnabled =
            if (storedVersion >= 32) {
                source.getBoolean(
                    KEY_HIDE_CARRIER_CONTROL_CENTER_ENABLED,
                    false,
                )
            } else {
                false
            },
        hideCarrierLockscreenEnabled =
            if (storedVersion >= 32) {
                source.getBoolean(
                    KEY_HIDE_CARRIER_LOCKSCREEN_ENABLED,
                    false,
                )
            } else {
                false
            },
        hideDataActivityIndicatorEnabled =
            storedVersion >= 51 &&
                source.getBoolean(
                    KEY_HIDE_DATA_ACTIVITY_INDICATOR_ENABLED,
                    false,
                ),
        hideDataActivityWifiEnabled =
            storedVersion >= 51 &&
                source.getBoolean(KEY_HIDE_DATA_ACTIVITY_WIFI_ENABLED, false),
        hideDataActivityBluetoothEnabled =
            storedVersion >= 51 &&
                source.getBoolean(
                    KEY_HIDE_DATA_ACTIVITY_BLUETOOTH_ENABLED,
                    false,
                ),
        hideDataActivityMobileDataEnabled =
            storedVersion >= 51 &&
                source.getBoolean(
                    KEY_HIDE_DATA_ACTIVITY_MOBILE_DATA_ENABLED,
                    false,
                ),
        removeCountdownEnabled =
            storedVersion >= 42 &&
                source.getBoolean(KEY_REMOVE_COUNTDOWN_ENABLED, false),
        removeCountdownGalleryRecycleDeleteEnabled =
            if (storedVersion >= 42) {
                source.getBoolean(
                    KEY_REMOVE_COUNTDOWN_GALLERY_RECYCLE_DELETE_ENABLED,
                    false,
                )
            } else {
                false
            },
        removeCountdownPhoneManagerAllowlistEnabled =
            if (storedVersion >= 49) {
                source.getBoolean(
                    KEY_REMOVE_COUNTDOWN_PHONE_MANAGER_ALLOWLIST_ENABLED,
                    false,
                )
            } else {
                false
            },
        hideSelectedNotificationsEnabled =
            storedVersion >= 45 &&
                source.getBoolean(
                    KEY_HIDE_SELECTED_NOTIFICATIONS_ENABLED,
                    false,
                ),
        hideNotificationDndEnabled =
            storedVersion >= 45 &&
                source.getBoolean(KEY_HIDE_NOTIFICATION_DND_ENABLED, false),
        hideNotificationDeveloperOptionsEnabled =
            storedVersion >= 46 &&
                source.getBoolean(
                    KEY_HIDE_NOTIFICATION_DEVELOPER_OPTIONS_ENABLED,
                    false,
                ),
        hideNotificationChargeCompleteEnabled =
            storedVersion >= 52 &&
                source.getBoolean(
                    KEY_HIDE_NOTIFICATION_CHARGE_COMPLETE_ENABLED,
                    false,
                ),
        notificationCenterDateFormatEnabled =
            storedVersion >= 53 &&
                source.getBoolean(
                    KEY_NOTIFICATION_CENTER_DATE_FORMAT_ENABLED,
                    false,
                ),
        notificationCenterDateFormat =
            if (storedVersion >= 53) {
                source.getString(KEY_NOTIFICATION_CENTER_DATE_FORMAT, null)
                    ?: DEFAULT_NOTIFICATION_CENTER_DATE_FORMAT
            } else {
                DEFAULT_NOTIFICATION_CENTER_DATE_FORMAT
            },
        removeScreenRecognitionPrivacyLimitEnabled =
            storedVersion >= 48 &&
                source.getBoolean(
                    KEY_REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT_ENABLED,
                    false,
                ),
        hideDeveloperModeEnabled =
            storedVersion >= 47 &&
                source.getBoolean(KEY_HIDE_DEVELOPER_MODE_ENABLED, false),
        filePickerDefaultFilesEnabled =
            storedVersion >= 44 &&
                source.getBoolean(KEY_FILE_PICKER_DEFAULT_FILES_ENABLED, false),
        hideDesktopTextEnabled =
            storedVersion >= 38 &&
                source.getBoolean(KEY_HIDE_DESKTOP_TEXT_ENABLED, false),
        hideDesktopAppsEnabled =
            storedVersion >= 50 &&
                source.getBoolean(KEY_HIDE_DESKTOP_APPS_ENABLED, false),
        hideDesktopApps =
            if (storedVersion >= 50) {
                source
                    .getString(KEY_HIDE_DESKTOP_APPS, null)
                    .orEmpty()
                    .split('|')
                    .mapNotNull(AppSelection::fromKey)
                    .toSet()
            } else {
                emptySet()
            },
        hideDesktopTextAppEnabled =
            storedVersion >= 38 &&
                source.getBoolean(KEY_HIDE_DESKTOP_TEXT_APP_ENABLED, false),
        hideDesktopTextFolderEnabled =
            storedVersion >= 38 &&
                source.getBoolean(KEY_HIDE_DESKTOP_TEXT_FOLDER_ENABLED, false),
        hideDesktopTextFolderAppEnabled =
            storedVersion >= 38 &&
                source.getBoolean(KEY_HIDE_DESKTOP_TEXT_FOLDER_APP_ENABLED, false),
        hideDesktopTextWidgetEnabled =
            storedVersion >= 38 &&
                source.getBoolean(KEY_HIDE_DESKTOP_TEXT_WIDGET_ENABLED, false),
        hideBatteryChargingIconEnabled =
            storedVersion >= 37 &&
                source.getBoolean(
                    KEY_HIDE_BATTERY_CHARGING_ICON_ENABLED,
                    false,
                ),
        skipInstallerScanEnabled =
            storedVersion >= 2 &&
                source.getBoolean(KEY_SKIP_INSTALLER_SCAN_ENABLED, false),
        removeInstallerDowngradeRestrictionEnabled =
            source.getBoolean(
                KEY_REMOVE_INSTALLER_DOWNGRADE_RESTRICTION_ENABLED,
                false,
            ),
        networkSpeedRefresh1sEnabled =
            source.getBoolean(KEY_NETWORK_SPEED_REFRESH_1S_ENABLED, false),
        networkSpeedRefreshIntervalMs =
            if (storedVersion >= 33) {
                source.getInt(
                    KEY_NETWORK_SPEED_REFRESH_INTERVAL_MS,
                    NETWORK_SPEED_REFRESH_INTERVAL_DEFAULT_MS,
                )
            } else {
                NETWORK_SPEED_REFRESH_INTERVAL_DEFAULT_MS
            },
        fluidCloudAutoHideEnabled =
            storedVersion >= 40 &&
                source.getBoolean(KEY_FLUID_CLOUD_AUTO_HIDE_ENABLED, false),
        fluidCloudAutoHideSeconds =
            if (storedVersion >= 40) {
                source.getInt(
                    KEY_FLUID_CLOUD_AUTO_HIDE_SECONDS,
                    FLUID_CLOUD_AUTO_HIDE_SECONDS_DEFAULT,
                )
            } else {
                FLUID_CLOUD_AUTO_HIDE_SECONDS_DEFAULT
            },
        removeHearingSafetyReminderEnabled =
            source.getBoolean(
                KEY_REMOVE_HEARING_SAFETY_REMINDER_ENABLED,
                false,
            ),
        removeVpnNetworkWarningEnabled =
            source.getBoolean(KEY_REMOVE_VPN_NETWORK_WARNING_ENABLED, false),
        vpnTetheringEnabled =
            storedVersion >= 43 &&
                source.getBoolean(KEY_VPN_TETHERING_ENABLED, false),
        disableThreeFingerAiMemoryEnabled =
            source.getBoolean(
                KEY_DISABLE_THREE_FINGER_AI_MEMORY_ENABLED,
                false,
            ),
        removeAppCloneLimitEnabled =
            storedVersion >= 39 &&
                source.getBoolean(KEY_REMOVE_APP_CLONE_LIMIT_ENABLED, false),
        allowAllAppsCloneEnabled =
            storedVersion >= 54 &&
                source.getBoolean(KEY_ALLOW_ALL_APPS_CLONE_ENABLED, false),
        allowAllAppsFloatingWindowEnabled =
            source.getBoolean(
                KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_ENABLED,
                false,
            ),
        allowAllAppsSplitScreenEnabled =
            source.getBoolean(
                KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_ENABLED,
                false,
            ),
        removeRecentSplitScreenEnabled =
            source.getBoolean(
                KEY_REMOVE_RECENT_SPLIT_SCREEN_ENABLED,
                false,
            ),
        showRecentMemoryInfoEnabled =
            source.getBoolean(
                KEY_SHOW_RECENT_MEMORY_INFO_ENABLED,
                false,
            ),
        recentAppIconDetailsEnabled =
            source.getBoolean(
                KEY_RECENT_APP_ICON_DETAILS_ENABLED,
                false,
            ),
        allowScreenCaptureEnabled =
            source.getBoolean(KEY_ALLOW_SCREEN_CAPTURE_ENABLED, false),
        forceDarkAllAppsEnabled =
            source.getBoolean(KEY_FORCE_DARK_ALL_APPS_ENABLED, false),
        darkSplashEnabled =
            source.getBoolean(KEY_DARK_SPLASH_ENABLED, false),
        corePatchEnabled =
            if (storedVersion >= 31) {
                source.getBoolean(KEY_CORE_PATCH_ENABLED, false)
            } else {
                false
            },
        corePatchOptions =
            CorePatchOption.entries
                .filter { option ->
                    source.getBoolean(option.preferenceKey, false)
                }.toSet()
                .let { selected ->
                    if (storedVersion < 35 && selected.isEmpty()) {
                        DEFAULT_CORE_PATCH_OPTIONS
                    } else {
                        selected
                    }
                },
        xiaobuMaterialEnabled =
            source.getBoolean(KEY_XIAOBU_MATERIAL_ENABLED, false),
        xiaobuSmartCornersEnabled =
            source.getBoolean(
                KEY_XIAOBU_SMART_CORNERS_ENABLED,
                true,
            ),
        xiaobuCustomStyleEnabled =
            source.getBoolean(
                KEY_XIAOBU_CUSTOM_STYLE_ENABLED,
                true,
            ),
        xiaobuStyleOpacityPercent =
            source.getInt(KEY_XIAOBU_STYLE_OPACITY_PERCENT, -1),
        xiaobuStyleBlurRadiusPx =
            source.getInt(KEY_XIAOBU_STYLE_BLUR_RADIUS_PX, -1),
        xiaobuFontWeightMode =
            if (storedVersion >= 34) {
                source.enumValue(
                    KEY_XIAOBU_FONT_WEIGHT_MODE,
                    XiaobuFontWeightMode.OFF,
                )
            } else if (
                storedVersion >= 29 &&
                    source.getBoolean(
                        KEY_XIAOBU_FONT_WEIGHT_ENABLED,
                        false,
                    )
            ) {
                XiaobuFontWeightMode.KEYBOARD_AND_CANDIDATES
            } else {
                XiaobuFontWeightMode.OFF
            },
        xiaobuFontWeight =
            if (storedVersion >= 29) {
                source.getInt(KEY_XIAOBU_FONT_WEIGHT, XIAOBU_FONT_WEIGHT_DEFAULT)
            } else {
                XIAOBU_FONT_WEIGHT_DEFAULT
            },
        uiScalePercent =
            source.getInt(KEY_UI_SCALE_PERCENT, DEFAULT_UI_SCALE_PERCENT),
        fontSizePercent =
            source.getInt(KEY_FONT_SIZE_PERCENT, DEFAULT_FONT_SIZE_PERCENT),
        themeMode = source.enumValue(KEY_THEME_MODE, ThemeMode.SYSTEM),
        accentColor = source.enumValue(KEY_ACCENT_COLOR, AccentColor.SYSTEM),
        language =
            source.enumValue(KEY_APP_LANGUAGE, AppLanguageMode.SYSTEM),
        hideModuleFromRecentsEnabled =
            source.getBoolean(
                KEY_HIDE_MODULE_FROM_RECENTS_ENABLED,
                false,
            ),
        hideModuleLauncherIconEnabled =
            if (storedVersion >= 30) {
                source.getBoolean(
                    KEY_HIDE_MODULE_LAUNCHER_ICON_ENABLED,
                    false,
                )
            } else {
                false
            },
        useFloatingBottomBarEnabled =
            source.getBoolean(
                KEY_USE_FLOATING_BOTTOM_BAR_ENABLED,
                true,
            ),
        verboseLogEnabled =
            if (storedVersion >= 41) {
                source.getBoolean(KEY_VERBOSE_LOG_ENABLED, false)
            } else {
                false
            },
        darkSplashExcludedApps =
            if (storedVersion >= 26) {
                source
                    .getString(KEY_DARK_SPLASH_EXCLUDED_APPS, null)
                    .orEmpty()
                    .split('|')
                    .mapNotNull(AppSelection::fromKey)
                    .toSet()
            } else {
                emptySet()
            },
        darkSplashApps =
            if (storedVersion >= 28) {
                source
                    .getString(KEY_DARK_SPLASH_APPS, null)
                    .orEmpty()
                    .split('|')
                    .mapNotNull(AppSelection::fromKey)
                    .toSet()
            } else {
                emptySet()
            },
        darkSplashSelectionMode =
            if (storedVersion >= 28) {
                source.enumValue(
                    KEY_DARK_SPLASH_SELECTION_MODE,
                    AppSelectionMode.ALL_APPS,
                )
            } else {
                AppSelectionMode.ALL_APPS
            },
        allowAllAppsFloatingWindowSelectionMode =
            if (storedVersion >= 28) {
                source.enumValue(
                    KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_SELECTION_MODE,
                    AppSelectionMode.ALL_APPS,
                )
            } else {
                AppSelectionMode.ALL_APPS
            },
        allowAllAppsSplitScreenSelectionMode =
            if (storedVersion >= 28) {
                source.enumValue(
                    KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_SELECTION_MODE,
                    AppSelectionMode.ALL_APPS,
                )
            } else {
                AppSelectionMode.ALL_APPS
            },
        allowAllAppsFloatingWindowApps =
            if (storedVersion >= 27) {
                source
                    .getString(KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_APPS, null)
                    .orEmpty()
                    .split('|')
                    .mapNotNull(AppSelection::fromKey)
                    .toSet()
            } else {
                emptySet()
            },
        allowAllAppsSplitScreenApps =
            if (storedVersion >= 27) {
                source
                    .getString(KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_APPS, null)
                    .orEmpty()
                    .split('|')
                    .mapNotNull(AppSelection::fromKey)
                    .toSet()
            } else {
                emptySet()
            },
        disableAppBrightnessEnabled =
            source.getBoolean(KEY_DISABLE_APP_BRIGHTNESS_ENABLED, false),
        disableAppBrightnessSelectionMode =
            if (storedVersion >= 36) {
                source.enumValue(
                    KEY_DISABLE_APP_BRIGHTNESS_SELECTION_MODE,
                    AppSelectionMode.ALL_APPS,
                )
            } else {
                AppSelectionMode.ALL_APPS
            },
        disableAppBrightnessApps =
            if (storedVersion >= 36) {
                source
                    .getString(KEY_DISABLE_APP_BRIGHTNESS_APPS, null)
                    .orEmpty()
                    .split('|')
                    .mapNotNull(AppSelection::fromKey)
                    .toSet()
            } else {
                emptySet()
            },
        revision = source.getLong(SettingsCodec.KEY_SETTINGS_REVISION, 0),
        schemaVersion = CURRENT_SCHEMA_VERSION,
    ).normalized()
}

private inline fun <reified T : Enum<T>> SettingsValueSource.enumValue(
    key: String,
    defaultValue: T,
): T =
    getString(key, null)
        ?.let { stored ->
            runCatching { enumValueOf<T>(stored) }.getOrNull()
        } ?: defaultValue
