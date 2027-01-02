package com.lookie.oenhance.contract

internal fun encodeSettings(settings: EnhancementSettings): EncodedSettings {

    val normalized = settings.normalized()
    val booleans =
        linkedMapOf(
            KEY_STATUS_BAR_SECONDS_ENABLED to
                normalized.statusBarSecondsEnabled,
            KEY_STATUS_BAR_ICON_SORT_ENABLED to
                normalized.statusBarIconSortEnabled,
            KEY_STATUS_BAR_ICON_ONLY_VISIBLE_ENABLED to
                normalized.statusBarIconOnlyVisibleEnabled,
            KEY_HIDE_STATUS_BAR_CARRIER_ENABLED to
                normalized.hideStatusBarCarrierEnabled,
            KEY_HIDE_CARRIER_NOTIFICATION_CENTER_ENABLED to
                normalized.hideCarrierNotificationCenterEnabled,
            KEY_HIDE_CARRIER_CONTROL_CENTER_ENABLED to
                normalized.hideCarrierControlCenterEnabled,
            KEY_HIDE_CARRIER_LOCKSCREEN_ENABLED to
                normalized.hideCarrierLockscreenEnabled,
            KEY_HIDE_DATA_ACTIVITY_INDICATOR_ENABLED to
                normalized.hideDataActivityIndicatorEnabled,
            KEY_HIDE_DATA_ACTIVITY_WIFI_ENABLED to
                normalized.hideDataActivityWifiEnabled,
            KEY_HIDE_DATA_ACTIVITY_BLUETOOTH_ENABLED to
                normalized.hideDataActivityBluetoothEnabled,
            KEY_HIDE_DATA_ACTIVITY_MOBILE_DATA_ENABLED to
                normalized.hideDataActivityMobileDataEnabled,
            KEY_REMOVE_COUNTDOWN_ENABLED to
                normalized.removeCountdownEnabled,
            KEY_REMOVE_COUNTDOWN_GALLERY_RECYCLE_DELETE_ENABLED to
                normalized.removeCountdownGalleryRecycleDeleteEnabled,
            KEY_REMOVE_COUNTDOWN_PHONE_MANAGER_ALLOWLIST_ENABLED to
                normalized.removeCountdownPhoneManagerAllowlistEnabled,
            KEY_HIDE_SELECTED_NOTIFICATIONS_ENABLED to
                normalized.hideSelectedNotificationsEnabled,
            KEY_HIDE_NOTIFICATION_DND_ENABLED to
                normalized.hideNotificationDndEnabled,
            KEY_HIDE_NOTIFICATION_DEVELOPER_OPTIONS_ENABLED to
                normalized.hideNotificationDeveloperOptionsEnabled,
            KEY_HIDE_NOTIFICATION_CHARGE_COMPLETE_ENABLED to
                normalized.hideNotificationChargeCompleteEnabled,
            KEY_NOTIFICATION_CENTER_DATE_FORMAT_ENABLED to
                normalized.notificationCenterDateFormatEnabled,
            KEY_REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT_ENABLED to
                normalized.removeScreenRecognitionPrivacyLimitEnabled,
            KEY_HIDE_DEVELOPER_MODE_ENABLED to
                normalized.hideDeveloperModeEnabled,
            KEY_FILE_PICKER_DEFAULT_FILES_ENABLED to
                normalized.filePickerDefaultFilesEnabled,
            KEY_HIDE_DESKTOP_TEXT_ENABLED to
                normalized.hideDesktopTextEnabled,
            KEY_HIDE_DESKTOP_APPS_ENABLED to
                normalized.hideDesktopAppsEnabled,
            KEY_HIDE_DESKTOP_TEXT_APP_ENABLED to
                normalized.hideDesktopTextAppEnabled,
            KEY_HIDE_DESKTOP_TEXT_FOLDER_ENABLED to
                normalized.hideDesktopTextFolderEnabled,
            KEY_HIDE_DESKTOP_TEXT_FOLDER_APP_ENABLED to
                normalized.hideDesktopTextFolderAppEnabled,
            KEY_HIDE_DESKTOP_TEXT_WIDGET_ENABLED to
                normalized.hideDesktopTextWidgetEnabled,
            KEY_HIDE_BATTERY_CHARGING_ICON_ENABLED to
                normalized.hideBatteryChargingIconEnabled,
            KEY_SKIP_INSTALLER_SCAN_ENABLED to
                normalized.skipInstallerScanEnabled,
            KEY_REMOVE_INSTALLER_DOWNGRADE_RESTRICTION_ENABLED to
                normalized.removeInstallerDowngradeRestrictionEnabled,
            KEY_NETWORK_SPEED_REFRESH_1S_ENABLED to
                normalized.networkSpeedRefresh1sEnabled,
            KEY_FLUID_CLOUD_AUTO_HIDE_ENABLED to
                normalized.fluidCloudAutoHideEnabled,
            KEY_REMOVE_HEARING_SAFETY_REMINDER_ENABLED to
                normalized.removeHearingSafetyReminderEnabled,
            KEY_REMOVE_VPN_NETWORK_WARNING_ENABLED to
                normalized.removeVpnNetworkWarningEnabled,
            KEY_VPN_TETHERING_ENABLED to
                normalized.vpnTetheringEnabled,
            KEY_DISABLE_THREE_FINGER_AI_MEMORY_ENABLED to
                normalized.disableThreeFingerAiMemoryEnabled,
            KEY_REMOVE_APP_CLONE_LIMIT_ENABLED to
                normalized.removeAppCloneLimitEnabled,
            KEY_ALLOW_ALL_APPS_CLONE_ENABLED to
                normalized.allowAllAppsCloneEnabled,
            KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_ENABLED to
                normalized.allowAllAppsFloatingWindowEnabled,
            KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_ENABLED to
                normalized.allowAllAppsSplitScreenEnabled,
            KEY_DISABLE_APP_BRIGHTNESS_ENABLED to
                normalized.disableAppBrightnessEnabled,
            KEY_REMOVE_RECENT_SPLIT_SCREEN_ENABLED to
                normalized.removeRecentSplitScreenEnabled,
            KEY_SHOW_RECENT_MEMORY_INFO_ENABLED to
                normalized.showRecentMemoryInfoEnabled,
            KEY_RECENT_APP_ICON_DETAILS_ENABLED to
                normalized.recentAppIconDetailsEnabled,
            KEY_ALLOW_SCREEN_CAPTURE_ENABLED to
                normalized.allowScreenCaptureEnabled,
            KEY_FORCE_DARK_ALL_APPS_ENABLED to
                normalized.forceDarkAllAppsEnabled,
            KEY_DARK_SPLASH_ENABLED to
                normalized.darkSplashEnabled,
            KEY_CORE_PATCH_ENABLED to normalized.corePatchEnabled,
            KEY_XIAOBU_MATERIAL_ENABLED to normalized.xiaobuMaterialEnabled,
            KEY_XIAOBU_SMART_CORNERS_ENABLED to
                normalized.xiaobuSmartCornersEnabled,
            KEY_XIAOBU_CUSTOM_STYLE_ENABLED to
                normalized.xiaobuCustomStyleEnabled,
            KEY_XIAOBU_FONT_WEIGHT_ENABLED to
                normalized.xiaobuFontWeightEnabled,
            KEY_HIDE_MODULE_FROM_RECENTS_ENABLED to
                normalized.hideModuleFromRecentsEnabled,
            KEY_HIDE_MODULE_LAUNCHER_ICON_ENABLED to
                normalized.hideModuleLauncherIconEnabled,
            KEY_USE_FLOATING_BOTTOM_BAR_ENABLED to
                normalized.useFloatingBottomBarEnabled,
            KEY_VERBOSE_LOG_ENABLED to normalized.verboseLogEnabled,
        )
    CorePatchOption.entries.forEach { option ->
        booleans[option.preferenceKey] =
            normalized.isCorePatchOptionSelected(option)
    }
    return EncodedSettings(
        booleans = booleans,
        ints =
            linkedMapOf(
                KEY_XIAOBU_STYLE_OPACITY_PERCENT to
                    normalized.xiaobuStyleOpacityPercent,
                KEY_XIAOBU_STYLE_BLUR_RADIUS_PX to
                    normalized.xiaobuStyleBlurRadiusPx,
                KEY_XIAOBU_FONT_WEIGHT to normalized.xiaobuFontWeight,
                KEY_NETWORK_SPEED_REFRESH_INTERVAL_MS to
                    normalized.networkSpeedRefreshIntervalMs,
                KEY_FLUID_CLOUD_AUTO_HIDE_SECONDS to
                    normalized.fluidCloudAutoHideSeconds,
                KEY_UI_SCALE_PERCENT to normalized.uiScalePercent,
                KEY_FONT_SIZE_PERCENT to normalized.fontSizePercent,
                KEY_SCHEMA_VERSION to CURRENT_SCHEMA_VERSION,
            ),
        longs = linkedMapOf(SettingsCodec.KEY_SETTINGS_REVISION to normalized.revision),
        strings =
            linkedMapOf(
                KEY_THEME_MODE to normalized.themeMode.name,
                KEY_ACCENT_COLOR to normalized.accentColor.name,
                KEY_APP_LANGUAGE to normalized.language.name,
                KEY_NOTIFICATION_CENTER_DATE_FORMAT to
                    normalized.notificationCenterDateFormat,
                KEY_XIAOBU_FONT_WEIGHT_MODE to
                    normalized.xiaobuFontWeightMode.name,
                KEY_STATUS_BAR_ICON_ORDER to
                    normalized.statusBarIconOrder.joinToString("|"),
                KEY_STATUS_BAR_ICON_MOVED to
                    normalized.statusBarIconMovedSlots
                        .sorted()
                        .joinToString("|"),
                KEY_STATUS_BAR_ICON_HIDDEN to
                    normalized.statusBarIconHiddenSlots
                        .sorted()
                        .joinToString("|"),
                KEY_DARK_SPLASH_EXCLUDED_APPS to
                    normalized.darkSplashExcludedApps
                        .map(AppSelection::key)
                        .sorted()
                        .joinToString("|"),
                KEY_DARK_SPLASH_APPS to
                    normalized.darkSplashApps
                        .map(AppSelection::key)
                        .sorted()
                        .joinToString("|"),
                KEY_DARK_SPLASH_SELECTION_MODE to
                    normalized.darkSplashSelectionMode.name,
                KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_SELECTION_MODE to
                    normalized.allowAllAppsFloatingWindowSelectionMode.name,
                KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_SELECTION_MODE to
                    normalized.allowAllAppsSplitScreenSelectionMode.name,
                KEY_DISABLE_APP_BRIGHTNESS_SELECTION_MODE to
                    normalized.disableAppBrightnessSelectionMode.name,
                KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_APPS to
                    normalized.allowAllAppsFloatingWindowApps
                        .map(AppSelection::key)
                        .sorted()
                        .joinToString("|"),
                KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_APPS to
                    normalized.allowAllAppsSplitScreenApps
                        .map(AppSelection::key)
                        .sorted()
                        .joinToString("|"),
                KEY_DISABLE_APP_BRIGHTNESS_APPS to
                    normalized.disableAppBrightnessApps
                        .map(AppSelection::key)
                        .sorted()
                        .joinToString("|"),
                KEY_HIDE_DESKTOP_APPS to
                    normalized.hideDesktopApps
                        .map(AppSelection::key)
                        .sorted()
                        .joinToString("|"),
            ),
    )
}

internal fun encodeSettingsForHooks(settings: EnhancementSettings): EncodedSettings {

    val encoded = encodeSettings(settings)
    return EncodedSettings(
        booleans =
            encoded.booleans.filterKeys { key ->
                key != KEY_HIDE_MODULE_FROM_RECENTS_ENABLED &&
                    key != KEY_HIDE_MODULE_LAUNCHER_ICON_ENABLED &&
                    key != KEY_STATUS_BAR_ICON_ONLY_VISIBLE_ENABLED
            },
        ints =
            encoded.ints.filterKeys { key ->
                key == KEY_XIAOBU_STYLE_OPACITY_PERCENT ||
                    key == KEY_XIAOBU_STYLE_BLUR_RADIUS_PX ||
                key == KEY_XIAOBU_FONT_WEIGHT ||
                    key == KEY_NETWORK_SPEED_REFRESH_INTERVAL_MS ||
                    key == KEY_FLUID_CLOUD_AUTO_HIDE_SECONDS ||
                    key == KEY_SCHEMA_VERSION
            },
        longs = encoded.longs,
        strings =
            linkedMapOf(
                KEY_STATUS_BAR_ICON_ORDER to
                    encoded.strings[KEY_STATUS_BAR_ICON_ORDER],
                KEY_STATUS_BAR_ICON_HIDDEN to
                    encoded.strings[KEY_STATUS_BAR_ICON_HIDDEN],
                KEY_DARK_SPLASH_EXCLUDED_APPS to
                    encoded.strings[KEY_DARK_SPLASH_EXCLUDED_APPS],
                KEY_DARK_SPLASH_APPS to
                    encoded.strings[KEY_DARK_SPLASH_APPS],
                KEY_DARK_SPLASH_SELECTION_MODE to
                    encoded.strings[KEY_DARK_SPLASH_SELECTION_MODE],
                KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_SELECTION_MODE to
                    encoded.strings[KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_SELECTION_MODE],
                KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_SELECTION_MODE to
                    encoded.strings[KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_SELECTION_MODE],
                KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_APPS to
                    encoded.strings[KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_APPS],
                KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_APPS to
                    encoded.strings[KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_APPS],
                KEY_DISABLE_APP_BRIGHTNESS_SELECTION_MODE to
                    encoded.strings[KEY_DISABLE_APP_BRIGHTNESS_SELECTION_MODE],
                KEY_DISABLE_APP_BRIGHTNESS_APPS to
                    encoded.strings[KEY_DISABLE_APP_BRIGHTNESS_APPS],
                KEY_HIDE_DESKTOP_APPS to
                    encoded.strings[KEY_HIDE_DESKTOP_APPS],
                KEY_XIAOBU_FONT_WEIGHT_MODE to
                    encoded.strings[KEY_XIAOBU_FONT_WEIGHT_MODE],
                KEY_NOTIFICATION_CENTER_DATE_FORMAT to
                    encoded.strings[KEY_NOTIFICATION_CENTER_DATE_FORMAT],
            ),
    )
}
