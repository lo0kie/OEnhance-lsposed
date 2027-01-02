package com.lookie.oenhance.contract

data class EnhancementSettings(
    val statusBarSecondsEnabled: Boolean = false,
    val statusBarIconSortEnabled: Boolean = false,
    val statusBarIconOrder: List<String> = emptyList(),
    val statusBarIconMovedSlots: Set<String> = emptySet(),
    val statusBarIconHiddenSlots: Set<String> = emptySet(),
    val statusBarIconOnlyVisibleEnabled: Boolean = false,
    val hideStatusBarCarrierEnabled: Boolean = false,
    val hideCarrierNotificationCenterEnabled: Boolean = false,
    val hideCarrierControlCenterEnabled: Boolean = false,
    val hideCarrierLockscreenEnabled: Boolean = false,
    val hideDataActivityIndicatorEnabled: Boolean = false,
    val hideDataActivityWifiEnabled: Boolean = false,
    val hideDataActivityBluetoothEnabled: Boolean = false,
    val hideDataActivityMobileDataEnabled: Boolean = false,
    val removeCountdownEnabled: Boolean = false,
    val removeCountdownGalleryRecycleDeleteEnabled: Boolean = false,
    val removeCountdownPhoneManagerAllowlistEnabled: Boolean = false,
    val filePickerDefaultFilesEnabled: Boolean = false,
    val hideDesktopTextEnabled: Boolean = false,
    val hideDesktopAppsEnabled: Boolean = false,
    val hideDesktopApps: Set<AppSelection> = emptySet(),
    val hideDesktopTextAppEnabled: Boolean = false,
    val hideDesktopTextFolderEnabled: Boolean = false,
    val hideDesktopTextFolderAppEnabled: Boolean = false,
    val hideDesktopTextWidgetEnabled: Boolean = false,
    val hideSelectedNotificationsEnabled: Boolean = false,
    val hideNotificationDndEnabled: Boolean = false,
    val hideNotificationDeveloperOptionsEnabled: Boolean = false,
    val hideNotificationChargeCompleteEnabled: Boolean = false,
    val notificationCenterDateFormatEnabled: Boolean = false,
    val notificationCenterDateFormat: String = DEFAULT_NOTIFICATION_CENTER_DATE_FORMAT,
    val removeScreenRecognitionPrivacyLimitEnabled: Boolean = false,
    val hideDeveloperModeEnabled: Boolean = false,
    val hideBatteryChargingIconEnabled: Boolean = false,
    val skipInstallerScanEnabled: Boolean = false,
    val removeInstallerDowngradeRestrictionEnabled: Boolean = false,
    val networkSpeedRefresh1sEnabled: Boolean = false,
    val networkSpeedRefreshIntervalMs: Int = NETWORK_SPEED_REFRESH_INTERVAL_DEFAULT_MS,
    val fluidCloudAutoHideEnabled: Boolean = false,
    val fluidCloudAutoHideSeconds: Int = FLUID_CLOUD_AUTO_HIDE_SECONDS_DEFAULT,
    val removeHearingSafetyReminderEnabled: Boolean = false,
    val removeVpnNetworkWarningEnabled: Boolean = false,
    val vpnTetheringEnabled: Boolean = false,
    val disableThreeFingerAiMemoryEnabled: Boolean = false,
    val removeAppCloneLimitEnabled: Boolean = false,
    val allowAllAppsCloneEnabled: Boolean = false,
    val allowAllAppsFloatingWindowEnabled: Boolean = false,
    val allowAllAppsSplitScreenEnabled: Boolean = false,
    val removeRecentSplitScreenEnabled: Boolean = false,
    val showRecentMemoryInfoEnabled: Boolean = false,
    val recentAppIconDetailsEnabled: Boolean = false,
    val allowScreenCaptureEnabled: Boolean = false,
    val forceDarkAllAppsEnabled: Boolean = false,
    val darkSplashEnabled: Boolean = false,
    val corePatchEnabled: Boolean = false,
    val corePatchOptions: Set<CorePatchOption> = DEFAULT_CORE_PATCH_OPTIONS,
    val xiaobuMaterialEnabled: Boolean = false,
    val xiaobuSmartCornersEnabled: Boolean = true,
    val xiaobuCustomStyleEnabled: Boolean = true,
    val xiaobuStyleOpacityPercent: Int = XIAOBU_STYLE_VALUE_FOLLOW_NATIVE,
    val xiaobuStyleBlurRadiusPx: Int = XIAOBU_STYLE_VALUE_FOLLOW_NATIVE,
    val xiaobuFontWeightMode: XiaobuFontWeightMode =
        XiaobuFontWeightMode.OFF,
    val xiaobuFontWeight: Int = XIAOBU_FONT_WEIGHT_DEFAULT,
    val uiScalePercent: Int = DEFAULT_UI_SCALE_PERCENT,
    val fontSizePercent: Int = DEFAULT_FONT_SIZE_PERCENT,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColor: AccentColor = AccentColor.SYSTEM,
    val language: AppLanguageMode = AppLanguageMode.SYSTEM,
    val hideModuleFromRecentsEnabled: Boolean = false,
    val hideModuleLauncherIconEnabled: Boolean = false,
    val useFloatingBottomBarEnabled: Boolean = true,
    val verboseLogEnabled: Boolean = false,
    val darkSplashSelectionMode: AppSelectionMode = AppSelectionMode.ALL_APPS,
    val allowAllAppsFloatingWindowSelectionMode: AppSelectionMode =
        AppSelectionMode.ALL_APPS,
    val allowAllAppsSplitScreenSelectionMode: AppSelectionMode =
        AppSelectionMode.ALL_APPS,
    val darkSplashExcludedApps: Set<AppSelection> = emptySet(),
    val darkSplashApps: Set<AppSelection> = emptySet(),
    val allowAllAppsFloatingWindowApps: Set<AppSelection> = emptySet(),
    val allowAllAppsSplitScreenApps: Set<AppSelection> = emptySet(),
    val disableAppBrightnessEnabled: Boolean = false,
    val disableAppBrightnessSelectionMode: AppSelectionMode = AppSelectionMode.ALL_APPS,
    val disableAppBrightnessApps: Set<AppSelection> = emptySet(),
    val revision: Long = 0,
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
) {
    val xiaobuFontWeightEnabled: Boolean
        get() = xiaobuFontWeightMode != XiaobuFontWeightMode.OFF

    fun selectionMode(key: AppSelectionKey): AppSelectionMode =
        when (key) {
            AppSelectionKey.DARK_SPLASH_APPS,
            AppSelectionKey.DARK_SPLASH_EXCLUDED_APPS,
            -> darkSplashSelectionMode
            AppSelectionKey.ALLOW_ALL_APPS_FLOATING_WINDOW ->
                allowAllAppsFloatingWindowSelectionMode
            AppSelectionKey.ALLOW_ALL_APPS_SPLIT_SCREEN ->
                allowAllAppsSplitScreenSelectionMode
            AppSelectionKey.DISABLE_APP_BRIGHTNESS ->
                disableAppBrightnessSelectionMode
            AppSelectionKey.HIDE_DESKTOP_APPS ->
                AppSelectionMode.SELECTED_APPS
        }

    fun withSelectionMode(
        key: AppSelectionKey,
        mode: AppSelectionMode,
    ): EnhancementSettings =
        when (key) {
            AppSelectionKey.DARK_SPLASH_APPS,
            AppSelectionKey.DARK_SPLASH_EXCLUDED_APPS,
            -> copy(darkSplashSelectionMode = mode)
            AppSelectionKey.ALLOW_ALL_APPS_FLOATING_WINDOW ->
                copy(allowAllAppsFloatingWindowSelectionMode = mode)
            AppSelectionKey.ALLOW_ALL_APPS_SPLIT_SCREEN ->
                copy(allowAllAppsSplitScreenSelectionMode = mode)
            AppSelectionKey.DISABLE_APP_BRIGHTNESS ->
                copy(disableAppBrightnessSelectionMode = mode)
            AppSelectionKey.HIDE_DESKTOP_APPS -> this
        }

    fun isAppSelected(
        key: AppSelectionKey,
        selection: AppSelection,
    ): Boolean =
        when (key) {
            AppSelectionKey.DARK_SPLASH_APPS -> selection in darkSplashApps
            AppSelectionKey.DARK_SPLASH_EXCLUDED_APPS ->
                selection in darkSplashExcludedApps
            AppSelectionKey.ALLOW_ALL_APPS_FLOATING_WINDOW ->
                selection in allowAllAppsFloatingWindowApps
            AppSelectionKey.ALLOW_ALL_APPS_SPLIT_SCREEN ->
                selection in allowAllAppsSplitScreenApps
            AppSelectionKey.DISABLE_APP_BRIGHTNESS ->
                selection in disableAppBrightnessApps
            AppSelectionKey.HIDE_DESKTOP_APPS -> selection in hideDesktopApps
        }

    fun appSelections(key: AppSelectionKey): Set<AppSelection> =
        when (key) {
            AppSelectionKey.DARK_SPLASH_APPS -> darkSplashApps
            AppSelectionKey.DARK_SPLASH_EXCLUDED_APPS -> darkSplashExcludedApps
            AppSelectionKey.ALLOW_ALL_APPS_FLOATING_WINDOW ->
                allowAllAppsFloatingWindowApps
            AppSelectionKey.ALLOW_ALL_APPS_SPLIT_SCREEN ->
                allowAllAppsSplitScreenApps
            AppSelectionKey.DISABLE_APP_BRIGHTNESS ->
                disableAppBrightnessApps
            AppSelectionKey.HIDE_DESKTOP_APPS -> hideDesktopApps
        }

    fun isAppSelected(
        key: AppSelectionKey,
        packageName: String,
        userId: Int? = null,
    ): Boolean =
        appSelections(key).any { selection ->
            selection.packageName == packageName &&
                (userId == null || selection.userId == userId)
        }

    fun withAppSelections(
        key: AppSelectionKey,
        selections: Set<AppSelection>,
    ): EnhancementSettings =
        when (key) {
            AppSelectionKey.DARK_SPLASH_APPS ->
                copy(darkSplashApps = selections)
            AppSelectionKey.DARK_SPLASH_EXCLUDED_APPS ->
                copy(darkSplashExcludedApps = selections)
            AppSelectionKey.ALLOW_ALL_APPS_FLOATING_WINDOW ->
                copy(allowAllAppsFloatingWindowApps = selections)
            AppSelectionKey.ALLOW_ALL_APPS_SPLIT_SCREEN ->
                copy(allowAllAppsSplitScreenApps = selections)
            AppSelectionKey.DISABLE_APP_BRIGHTNESS ->
                copy(disableAppBrightnessApps = selections)
            AppSelectionKey.HIDE_DESKTOP_APPS ->
                copy(hideDesktopApps = selections)
        }

    fun isFeatureEnabled(feature: EnhancementFeature): Boolean =
        when (feature) {
            EnhancementFeature.STATUS_BAR_SECONDS -> statusBarSecondsEnabled
            EnhancementFeature.STATUS_BAR_ICON_SORT -> statusBarIconSortEnabled
            EnhancementFeature.HIDE_STATUS_BAR_CARRIER -> hideStatusBarCarrierEnabled
            EnhancementFeature.HIDE_DATA_ACTIVITY_INDICATOR ->
                hideDataActivityIndicatorEnabled
            EnhancementFeature.HIDE_DESKTOP_TEXT -> hideDesktopTextEnabled
            EnhancementFeature.HIDE_DESKTOP_APPS -> hideDesktopAppsEnabled
            EnhancementFeature.HIDE_SELECTED_NOTIFICATIONS ->
                hideSelectedNotificationsEnabled
            EnhancementFeature.NOTIFICATION_CENTER_DATE_FORMAT ->
                notificationCenterDateFormatEnabled
            EnhancementFeature.REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT ->
                removeScreenRecognitionPrivacyLimitEnabled
            EnhancementFeature.HIDE_DEVELOPER_MODE -> hideDeveloperModeEnabled
            EnhancementFeature.REMOVE_COUNTDOWN -> removeCountdownEnabled
            EnhancementFeature.FILE_PICKER_DEFAULT_FILES -> filePickerDefaultFilesEnabled
            EnhancementFeature.HIDE_BATTERY_CHARGING_ICON -> hideBatteryChargingIconEnabled
            EnhancementFeature.SKIP_INSTALLER_SCAN -> skipInstallerScanEnabled
            EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION ->
                removeInstallerDowngradeRestrictionEnabled
            EnhancementFeature.NETWORK_SPEED_REFRESH_1S -> networkSpeedRefresh1sEnabled
            EnhancementFeature.FLUID_CLOUD_AUTO_HIDE -> fluidCloudAutoHideEnabled
            EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER ->
                removeHearingSafetyReminderEnabled
            EnhancementFeature.REMOVE_VPN_NETWORK_WARNING -> removeVpnNetworkWarningEnabled
            EnhancementFeature.VPN_TETHERING -> vpnTetheringEnabled
            EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY ->
                disableThreeFingerAiMemoryEnabled
            EnhancementFeature.REMOVE_APP_CLONE_LIMIT -> removeAppCloneLimitEnabled
            EnhancementFeature.ALLOW_ALL_APPS_CLONE -> allowAllAppsCloneEnabled
            EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW ->
                allowAllAppsFloatingWindowEnabled
            EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN ->
                allowAllAppsSplitScreenEnabled
            EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN ->
                removeRecentSplitScreenEnabled
            EnhancementFeature.SHOW_RECENT_MEMORY_INFO ->
                showRecentMemoryInfoEnabled
            EnhancementFeature.RECENT_APP_ICON_DETAILS ->
                recentAppIconDetailsEnabled
            EnhancementFeature.ALLOW_SCREEN_CAPTURE -> allowScreenCaptureEnabled
            EnhancementFeature.FORCE_DARK_ALL_APPS -> forceDarkAllAppsEnabled
            EnhancementFeature.DARK_SPLASH -> darkSplashEnabled
            EnhancementFeature.DISABLE_APP_BRIGHTNESS -> disableAppBrightnessEnabled
            EnhancementFeature.XIAOBU_MATERIAL -> xiaobuMaterialEnabled
            EnhancementFeature.XIAOBU_FONT_WEIGHT -> xiaobuFontWeightEnabled
            EnhancementFeature.CORE_PATCH -> corePatchEnabled
            else -> false
        }

    fun isCorePatchEnabled(option: CorePatchOption): Boolean =
        corePatchEnabled && option in corePatchOptions

    fun isCorePatchOptionSelected(option: CorePatchOption): Boolean =
        option in corePatchOptions

    fun isHideCarrierSurfaceEnabled(surface: HideCarrierSurface): Boolean =
        when (surface) {
            HideCarrierSurface.NOTIFICATION_CENTER ->
                hideCarrierNotificationCenterEnabled
            HideCarrierSurface.CONTROL_CENTER ->
                hideCarrierControlCenterEnabled
            HideCarrierSurface.LOCKSCREEN ->
                hideCarrierLockscreenEnabled
        }

    fun withHideCarrierSurfaces(hidden: Set<HideCarrierSurface>): EnhancementSettings =
        copy(
            hideStatusBarCarrierEnabled = hidden.isNotEmpty(),
            hideCarrierNotificationCenterEnabled =
                HideCarrierSurface.NOTIFICATION_CENTER in hidden,
            hideCarrierControlCenterEnabled =
                HideCarrierSurface.CONTROL_CENTER in hidden,
            hideCarrierLockscreenEnabled = HideCarrierSurface.LOCKSCREEN in hidden,
        )

    fun isDataActivityIndicatorTargetEnabled(
        target: DataActivityIndicatorTarget,
    ): Boolean =
        when (target) {
            DataActivityIndicatorTarget.WIFI -> hideDataActivityWifiEnabled
            DataActivityIndicatorTarget.BLUETOOTH ->
                hideDataActivityBluetoothEnabled
            DataActivityIndicatorTarget.MOBILE_DATA ->
                hideDataActivityMobileDataEnabled
        }

    fun withHideDataActivityIndicatorTargets(
        targets: Set<DataActivityIndicatorTarget>,
    ): EnhancementSettings =
        copy(
            hideDataActivityIndicatorEnabled = targets.isNotEmpty(),
            hideDataActivityWifiEnabled =
                DataActivityIndicatorTarget.WIFI in targets,
            hideDataActivityBluetoothEnabled =
                DataActivityIndicatorTarget.BLUETOOTH in targets,
            hideDataActivityMobileDataEnabled =
                DataActivityIndicatorTarget.MOBILE_DATA in targets,
        )

    fun isHideDesktopTextTargetEnabled(target: HideDesktopTextTarget): Boolean =
        when (target) {
            HideDesktopTextTarget.APP -> hideDesktopTextAppEnabled
            HideDesktopTextTarget.FOLDER -> hideDesktopTextFolderEnabled
            HideDesktopTextTarget.FOLDER_APP -> hideDesktopTextFolderAppEnabled
            HideDesktopTextTarget.WIDGET -> hideDesktopTextWidgetEnabled
        }

    fun withRemoveCountdownTargets(
        targets: Set<RemoveCountdownTarget>,
    ): EnhancementSettings =
        copy(
            removeCountdownEnabled = targets.isNotEmpty(),
            removeCountdownGalleryRecycleDeleteEnabled =
                RemoveCountdownTarget.GALLERY_RECYCLE_DELETE in targets,
            removeCountdownPhoneManagerAllowlistEnabled =
                RemoveCountdownTarget.PHONE_MANAGER_ALLOWLIST in targets,
        )

    fun isRemoveCountdownTargetEnabled(target: RemoveCountdownTarget): Boolean =
        when (target) {
            RemoveCountdownTarget.GALLERY_RECYCLE_DELETE ->
                removeCountdownGalleryRecycleDeleteEnabled
            RemoveCountdownTarget.PHONE_MANAGER_ALLOWLIST ->
                removeCountdownPhoneManagerAllowlistEnabled
        }

    fun withHideDesktopTextTargets(hidden: Set<HideDesktopTextTarget>): EnhancementSettings =
        copy(
            hideDesktopTextEnabled = hidden.isNotEmpty(),
            hideDesktopTextAppEnabled = HideDesktopTextTarget.APP in hidden,
            hideDesktopTextFolderEnabled = HideDesktopTextTarget.FOLDER in hidden,
            hideDesktopTextFolderAppEnabled = HideDesktopTextTarget.FOLDER_APP in hidden,
            hideDesktopTextWidgetEnabled = HideDesktopTextTarget.WIDGET in hidden,
        )

    fun isHideNotificationTargetEnabled(target: HideNotificationTarget): Boolean =
        when (target) {
            HideNotificationTarget.DND_ENABLED -> hideNotificationDndEnabled
            HideNotificationTarget.DEVELOPER_OPTIONS_ENABLED ->
                hideNotificationDeveloperOptionsEnabled
            HideNotificationTarget.CHARGE_COMPLETE ->
                hideNotificationChargeCompleteEnabled
        }

    fun withHideNotificationTargets(
        targets: Set<HideNotificationTarget>,
    ): EnhancementSettings =
        copy(
            hideSelectedNotificationsEnabled = targets.isNotEmpty(),
            hideNotificationDndEnabled =
                HideNotificationTarget.DND_ENABLED in targets,
            hideNotificationDeveloperOptionsEnabled =
                HideNotificationTarget.DEVELOPER_OPTIONS_ENABLED in targets,
            hideNotificationChargeCompleteEnabled =
                HideNotificationTarget.CHARGE_COMPLETE in targets,
        )

    fun withFeatureEnabled(
        feature: EnhancementFeature,
        enabled: Boolean,
    ): EnhancementSettings =
        when (feature) {
            EnhancementFeature.STATUS_BAR_SECONDS ->
                copy(statusBarSecondsEnabled = enabled)
            EnhancementFeature.STATUS_BAR_ICON_SORT ->
                copy(statusBarIconSortEnabled = enabled)
            EnhancementFeature.HIDE_STATUS_BAR_CARRIER ->
                copy(hideStatusBarCarrierEnabled = enabled)
            EnhancementFeature.HIDE_DATA_ACTIVITY_INDICATOR ->
                copy(hideDataActivityIndicatorEnabled = enabled)
            EnhancementFeature.HIDE_DESKTOP_TEXT ->
                copy(hideDesktopTextEnabled = enabled)
            EnhancementFeature.HIDE_DESKTOP_APPS ->
                copy(hideDesktopAppsEnabled = enabled)
            EnhancementFeature.HIDE_SELECTED_NOTIFICATIONS ->
                copy(hideSelectedNotificationsEnabled = enabled)
            EnhancementFeature.NOTIFICATION_CENTER_DATE_FORMAT ->
                copy(notificationCenterDateFormatEnabled = enabled)
            EnhancementFeature.REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT ->
                copy(removeScreenRecognitionPrivacyLimitEnabled = enabled)
            EnhancementFeature.HIDE_DEVELOPER_MODE ->
                copy(hideDeveloperModeEnabled = enabled)
            EnhancementFeature.REMOVE_COUNTDOWN ->
                copy(removeCountdownEnabled = enabled)
            EnhancementFeature.FILE_PICKER_DEFAULT_FILES ->
                copy(filePickerDefaultFilesEnabled = enabled)
            EnhancementFeature.HIDE_BATTERY_CHARGING_ICON ->
                copy(hideBatteryChargingIconEnabled = enabled)
            EnhancementFeature.SKIP_INSTALLER_SCAN ->
                copy(skipInstallerScanEnabled = enabled)
            EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION ->
                copy(removeInstallerDowngradeRestrictionEnabled = enabled)
            EnhancementFeature.NETWORK_SPEED_REFRESH_1S ->
                copy(networkSpeedRefresh1sEnabled = enabled)
            EnhancementFeature.FLUID_CLOUD_AUTO_HIDE ->
                copy(fluidCloudAutoHideEnabled = enabled)
            EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER ->
                copy(removeHearingSafetyReminderEnabled = enabled)
            EnhancementFeature.REMOVE_VPN_NETWORK_WARNING ->
                copy(removeVpnNetworkWarningEnabled = enabled)
            EnhancementFeature.VPN_TETHERING ->
                copy(vpnTetheringEnabled = enabled)
            EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY ->
                copy(disableThreeFingerAiMemoryEnabled = enabled)
            EnhancementFeature.REMOVE_APP_CLONE_LIMIT ->
                copy(removeAppCloneLimitEnabled = enabled)
            EnhancementFeature.ALLOW_ALL_APPS_CLONE ->
                copy(allowAllAppsCloneEnabled = enabled)
            EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW ->
                copy(allowAllAppsFloatingWindowEnabled = enabled)
            EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN ->
                copy(allowAllAppsSplitScreenEnabled = enabled)
            EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN ->
                copy(removeRecentSplitScreenEnabled = enabled)
            EnhancementFeature.SHOW_RECENT_MEMORY_INFO ->
                copy(showRecentMemoryInfoEnabled = enabled)
            EnhancementFeature.RECENT_APP_ICON_DETAILS ->
                copy(recentAppIconDetailsEnabled = enabled)
            EnhancementFeature.ALLOW_SCREEN_CAPTURE ->
                copy(allowScreenCaptureEnabled = enabled)
            EnhancementFeature.FORCE_DARK_ALL_APPS ->
                copy(forceDarkAllAppsEnabled = enabled)
            EnhancementFeature.DARK_SPLASH -> copy(darkSplashEnabled = enabled)
            EnhancementFeature.DISABLE_APP_BRIGHTNESS ->
                copy(disableAppBrightnessEnabled = enabled)
            EnhancementFeature.XIAOBU_MATERIAL ->
                copy(xiaobuMaterialEnabled = enabled)
            EnhancementFeature.XIAOBU_FONT_WEIGHT ->
                withXiaobuFontWeightEnabled(enabled)
            EnhancementFeature.CORE_PATCH ->
                copy(corePatchEnabled = enabled)
            else -> this
        }

    fun withXiaobuFontWeightMode(
        mode: XiaobuFontWeightMode,
    ): EnhancementSettings = copy(xiaobuFontWeightMode = mode)

    fun withXiaobuFontWeightEnabled(enabled: Boolean): EnhancementSettings =
        copy(
            xiaobuFontWeightMode =
                if (!enabled) {
                    XiaobuFontWeightMode.OFF
                } else if (xiaobuFontWeightMode == XiaobuFontWeightMode.OFF) {
                    XiaobuFontWeightMode.KEYBOARD_AND_CANDIDATES
                } else {
                    xiaobuFontWeightMode
                },
        )

    fun withCorePatchOption(
        option: CorePatchOption,
        enabled: Boolean,
    ): EnhancementSettings {
        if (
            enabled &&
                option.requiredOptions.any { required ->
                    required !in corePatchOptions
                }
        ) {
            return this
        }
        val updated = corePatchOptions.toMutableSet()
        if (enabled) {
            updated.add(option)
        } else {
            updated.remove(option)
            CorePatchOption.entries
                .filter { candidate -> option in candidate.requiredOptions }
                .forEach(updated::remove)
        }
        return copy(
            corePatchEnabled = true,
            corePatchOptions = updated,
        ).normalized()
    }

    fun normalized(): EnhancementSettings {
        val normalizedOptions = corePatchOptions.toMutableSet()
        CorePatchOption.entries.forEach { option ->
            if (option.requiredOptions.any { required -> required !in normalizedOptions }) {
                normalizedOptions.remove(option)
            }
        }
        val normalizedOrder =
            statusBarIconOrder
                .map(String::trim)
                .filter(String::isNotEmpty)
                .distinct()
        return copy(
            corePatchOptions = normalizedOptions,
            statusBarIconOrder = normalizedOrder,
            statusBarIconMovedSlots =
                statusBarIconMovedSlots
                    .mapNotNullTo(linkedSetOf()) { slot ->
                        val canonical = canonicalStatusBarIconSlot(slot)
                        val actual =
                            normalizedOrder.firstOrNull { candidate ->
                                canonicalStatusBarIconSlot(candidate) == canonical
                            } ?: return@mapNotNullTo null
                        val index = normalizedOrder.indexOf(actual)
                        val defaultIndex =
                            DEFAULT_STATUS_BAR_ICON_ORDER.indexOfFirst { candidate ->
                                canonicalStatusBarIconSlot(candidate) == canonical
                            }
                        if (index >= 0 && defaultIndex != index) actual else null
                    },
            statusBarIconHiddenSlots =
                statusBarIconHiddenSlots
                    .filterTo(linkedSetOf()) { slot ->
                        slot in DEFAULT_STATUS_BAR_ICON_ORDER
                    },
            xiaobuStyleOpacityPercent =
                normalizeXiaobuStyleOpacityPercent(xiaobuStyleOpacityPercent),
            xiaobuStyleBlurRadiusPx =
                normalizeXiaobuStyleBlurRadiusPx(xiaobuStyleBlurRadiusPx),
            xiaobuFontWeight = normalizeXiaobuFontWeight(xiaobuFontWeight),
            uiScalePercent = normalizeUiScalePercent(uiScalePercent),
            fontSizePercent = normalizeFontSizePercent(fontSizePercent),
            networkSpeedRefreshIntervalMs =
                normalizeNetworkSpeedRefreshIntervalMs(networkSpeedRefreshIntervalMs),
            fluidCloudAutoHideSeconds =
                normalizeFluidCloudAutoHideSeconds(fluidCloudAutoHideSeconds),
            notificationCenterDateFormat =
                normalizeNotificationCenterDateFormat(notificationCenterDateFormat),
            schemaVersion = CURRENT_SCHEMA_VERSION,
        )
    }
}
