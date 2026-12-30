package com.lookie.oenhance.contract

enum class EnhancementFeature {
    STATUS_BAR_SECONDS,
    STATUS_BAR_ICON_SORT,
    HIDE_STATUS_BAR_CARRIER,
    HIDE_DESKTOP_TEXT,
    HIDE_DESKTOP_APPS,
    HIDE_SELECTED_NOTIFICATIONS,
    REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT,
    HIDE_DEVELOPER_MODE,
    REMOVE_COUNTDOWN,
    FILE_PICKER_DEFAULT_FILES,
    HIDE_BATTERY_CHARGING_ICON,
    SKIP_INSTALLER_SCAN,
    REMOVE_INSTALLER_DOWNGRADE_RESTRICTION,
    NETWORK_SPEED_REFRESH_1S,
    REMOVE_HEARING_SAFETY_REMINDER,
    REMOVE_VPN_NETWORK_WARNING,
    VPN_TETHERING,
    DISABLE_THREE_FINGER_AI_MEMORY,
    REMOVE_APP_CLONE_LIMIT,
    FLUID_CLOUD_AUTO_HIDE,
    ALLOW_ALL_APPS_FLOATING_WINDOW,
    ALLOW_ALL_APPS_SPLIT_SCREEN,
    REMOVE_RECENT_SPLIT_SCREEN,
    SHOW_RECENT_MEMORY_INFO,
    RECENT_APP_ICON_DETAILS,
    CORE_PATCH,
    ALLOW_SCREEN_CAPTURE,
    FORCE_DARK_ALL_APPS,
    XIAOBU_MATERIAL,
    XIAOBU_FONT_WEIGHT,
    DARK_SPLASH,
    DISABLE_APP_BRIGHTNESS,
    ICON_STYLE,
}

enum class FeatureCategory {
    STATUS_BAR_AND_NOTIFICATIONS,
    LAUNCHER_AND_DISPLAY,
    MULTITASKING,
    SYSTEM_BEHAVIOR,
    INSTALLER_AND_SECURITY,
}

enum class CorePatchOption(
    val preferenceKey: String,
) {
    ALLOW_DOWNGRADE("core_patch_allow_downgrade"),
    BYPASS_MIN_SDK("core_patch_bypass_min_sdk"),
    BYPASS_SIGNATURE_VERIFICATION("core_patch_bypass_signature_verification"),
    BYPASS_RESOURCE_ARSC_RESTRICTIONS(
        "core_patch_bypass_resource_arsc_restrictions",
    ),
    ALLOW_SIGNATURE_MISMATCH("core_patch_allow_signature_mismatch"),
    BYPASS_EXACT_SIGNATURE_MATCH("core_patch_bypass_exact_signature_match"),
    USE_PREVIOUS_SIGNATURES("core_patch_use_previous_signatures"),
    BYPASS_SHARED_USER("core_patch_bypass_shared_user"),
    ALLOW_SYSTEM_APP_HIDDEN_APIS("core_patch_allow_system_app_hidden_apis"),
    DISABLE_VERIFICATION_AGENT("core_patch_disable_verification_agent"),
    DISABLE_DEVELOPER_VERIFICATION(
        "core_patch_disable_developer_verification",
    ),
    ;

    val requiredOptions: Set<CorePatchOption>
        get() =
            when (this) {
                USE_PREVIOUS_SIGNATURES,
                BYPASS_SHARED_USER,
                -> setOf(ALLOW_SIGNATURE_MISMATCH)
                else -> emptySet()
            }
}

val DEFAULT_CORE_PATCH_OPTIONS: Set<CorePatchOption> =
    setOf(CorePatchOption.ALLOW_DOWNGRADE)

enum class FeatureAvailability {
    PLANNED,
    READY,
    DISABLED,
}

enum class FeatureDestination {
    STATUS_BAR_TIME_DISPLAY,
    STATUS_BAR_ICON_ORDER,
    THIRD_PARTY_DARK_MODE,
    RECENT_TASK_MANAGEMENT,
    CORE_PATCH_PAGE,
    XIAOBU_MATERIAL_PAGE,
    DARK_SPLASH_EXCLUDED_APPS,
    DARK_SPLASH_APPS,
    ALLOW_ALL_APPS_FLOATING_WINDOW_APPS,
    ALLOW_ALL_APPS_SPLIT_SCREEN_APPS,
    DISABLE_APP_BRIGHTNESS_APPS,
    HIDE_DESKTOP_APPS,
}

enum class AppSelectionMode {
    ALL_APPS,
    SELECTED_APPS,
}

enum class LsposedScope(
    val identifier: String,
) {
    SYSTEM_FRAMEWORK(SYSTEM_FRAMEWORK_SCOPE),
    SYSTEM_UI(SYSTEM_UI_PACKAGE),
    LAUNCHER(LAUNCHER_PACKAGE),
    SETTINGS(SETTINGS_PACKAGE),
    PACKAGE_INSTALLER(PACKAGE_INSTALLER_PACKAGE),
    SUBSYSTEM(SUBSYSTEM_PACKAGE),
    NETWORK_SERVICE(NETWORK_SERVICE_PACKAGE),
    SCREENSHOT(OPLUS_SCREENSHOT_PACKAGE),
    APP_PLATFORM(OPLUS_APP_PLATFORM_PACKAGE),
    SCREEN_RECORDER(OPLUS_SCREEN_RECORDER_PACKAGE),
    XIAOBU_KEYBOARD(XIAOBU_KEYBOARD_PACKAGE),
    GALLERY(GALLERY_PACKAGE),
    PHONE_MANAGER(PHONE_MANAGER_PACKAGE),
    FILE_MANAGER(FILE_MANAGER_PACKAGE),
    SCREEN_RECOGNITION(SCREEN_RECOGNITION_PACKAGE),
    TETHERING(TETHERING_PACKAGE),
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class AccentColor {
    SYSTEM,
    BLUE,
    GREEN,
    ORANGE,
    PURPLE,
    PINK,
}

enum class AppLanguageMode {
    SYSTEM,
    ZH_CN,
}

enum class XiaobuFontWeightMode {
    OFF,
    KEYBOARD_ONLY,
    KEYBOARD_AND_CANDIDATES,
}

enum class HideCarrierSurface {
    NOTIFICATION_CENTER,
    CONTROL_CENTER,
    LOCKSCREEN,
}

enum class HideDesktopTextTarget {
    APP,
    FOLDER,
    FOLDER_APP,
    WIDGET,
}

enum class HideNotificationTarget {
    DND_ENABLED,
    DEVELOPER_OPTIONS_ENABLED,
}

enum class RemoveCountdownTarget {
    GALLERY_RECYCLE_DELETE,
    PHONE_MANAGER_ALLOWLIST,
}

enum class AppSelectionKey(
    val preferenceKey: String,
) {
    DARK_SPLASH_APPS(KEY_DARK_SPLASH_APPS),
    DARK_SPLASH_EXCLUDED_APPS(KEY_DARK_SPLASH_EXCLUDED_APPS),
    ALLOW_ALL_APPS_FLOATING_WINDOW(KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_APPS),
    ALLOW_ALL_APPS_SPLIT_SCREEN(KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_APPS),
    DISABLE_APP_BRIGHTNESS(KEY_DISABLE_APP_BRIGHTNESS_APPS),
    HIDE_DESKTOP_APPS(KEY_HIDE_DESKTOP_APPS),
}

data class AppSelection(
    val packageName: String,
    val userId: Int = 0,
) {
    val key: String = "$userId:$packageName"

    companion object {
        fun fromKey(key: String): AppSelection? {
            val separator = key.indexOf(':')
            if (separator <= 0) return null
            val userId = key.substring(0, separator).toIntOrNull() ?: return null
            val packageName = key.substring(separator + 1)
            if (packageName.isEmpty()) return null
            return AppSelection(packageName, userId)
        }
    }
}

data class FeatureDefinition(
    val feature: EnhancementFeature,
    val category: FeatureCategory,
    val availability: FeatureAvailability = FeatureAvailability.PLANNED,
    val hasInlineSwitch: Boolean = true,
    val destination: FeatureDestination? = null,
    val requiredScopes: Set<LsposedScope> = emptySet(),
)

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
            EnhancementFeature.HIDE_DESKTOP_TEXT -> hideDesktopTextEnabled
            EnhancementFeature.HIDE_DESKTOP_APPS -> hideDesktopAppsEnabled
            EnhancementFeature.HIDE_SELECTED_NOTIFICATIONS ->
                hideSelectedNotificationsEnabled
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
            EnhancementFeature.HIDE_DESKTOP_TEXT ->
                copy(hideDesktopTextEnabled = enabled)
            EnhancementFeature.HIDE_DESKTOP_APPS ->
                copy(hideDesktopAppsEnabled = enabled)
            EnhancementFeature.HIDE_SELECTED_NOTIFICATIONS ->
                copy(hideSelectedNotificationsEnabled = enabled)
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
            schemaVersion = CURRENT_SCHEMA_VERSION,
        )
    }
}

data class PlatformInfo(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val sdkInt: Int,
    val displayId: String,
    val kernelVersion: String,
    val appVersion: String,
)

data class ModuleRuntimeInfo(
    val available: Boolean = false,
    val frameworkName: String = "",
    val frameworkApiVersion: Int = -1,
    val frameworkVersion: String = "",
    val frameworkVersionCode: Long = -1L,
    val runtimeName: String = "",
    val compiledTimestampMillis: Long = 0L,
    val moduleActive: Boolean = false,
    val hostEnvironment: Boolean = false,
    val channelVersionMismatchPackages: Set<String> = emptySet(),
)

fun normalizeUiScalePercent(value: Int): Int =
    normalizePercent(
        value = value,
        min = UI_SCALE_MIN_PERCENT,
        max = UI_SCALE_MAX_PERCENT,
        step = UI_SCALE_STEP_PERCENT,
    )

fun normalizeFontSizePercent(value: Int): Int =
    normalizePercent(
        value = value,
        min = FONT_SIZE_MIN_PERCENT,
        max = FONT_SIZE_MAX_PERCENT,
        step = FONT_SIZE_STEP_PERCENT,
    )

fun normalizeXiaobuStyleOpacityPercent(value: Int): Int =
    if (value in XIAOBU_STYLE_OPACITY_MIN_PERCENT..XIAOBU_STYLE_OPACITY_MAX_PERCENT) {
        normalizePercent(
            value = value,
            min = XIAOBU_STYLE_OPACITY_MIN_PERCENT,
            max = XIAOBU_STYLE_OPACITY_MAX_PERCENT,
            step = XIAOBU_STYLE_OPACITY_STEP_PERCENT,
        )
    } else {
        XIAOBU_STYLE_VALUE_FOLLOW_NATIVE
    }

fun normalizeXiaobuStyleBlurRadiusPx(value: Int): Int =
    if (value in XIAOBU_STYLE_BLUR_MIN_PX..XIAOBU_STYLE_BLUR_MAX_PX) {
        normalizePercent(
            value = value,
            min = XIAOBU_STYLE_BLUR_MIN_PX,
            max = XIAOBU_STYLE_BLUR_MAX_PX,
            step = XIAOBU_STYLE_BLUR_STEP_PX,
        )
    } else {
        XIAOBU_STYLE_VALUE_FOLLOW_NATIVE
    }

fun normalizeXiaobuFontWeight(value: Int): Int =
    normalizePercent(
        value = value,
        min = XIAOBU_FONT_WEIGHT_MIN,
        max = XIAOBU_FONT_WEIGHT_MAX,
        step = XIAOBU_FONT_WEIGHT_STEP,
    )

fun normalizeNetworkSpeedRefreshIntervalMs(value: Int): Int =
    normalizePercent(
        value = value,
        min = NETWORK_SPEED_REFRESH_INTERVAL_MIN_MS,
        max = NETWORK_SPEED_REFRESH_INTERVAL_MAX_MS,
        step = NETWORK_SPEED_REFRESH_INTERVAL_STEP_MS,
    )

fun normalizeFluidCloudAutoHideSeconds(value: Int): Int =
    normalizePercent(
        value = value,
        min = FLUID_CLOUD_AUTO_HIDE_SECONDS_MIN,
        max = FLUID_CLOUD_AUTO_HIDE_SECONDS_MAX,
        step = FLUID_CLOUD_AUTO_HIDE_SECONDS_STEP,
    )

private fun normalizePercent(
    value: Int,
    min: Int,
    max: Int,
    step: Int,
): Int {
    val clamped = value.coerceIn(min, max)
    val offset = clamped - min
    return (min + ((offset + step / 2) / step) * step).coerceIn(min, max)
}

data class DashboardSnapshot(
    val settings: EnhancementSettings,
    val features: List<FeatureDefinition>,
    val platform: PlatformInfo,
    val moduleRuntime: ModuleRuntimeInfo = ModuleRuntimeInfo(),
    val scopePackages: Set<String> = emptySet(),
    val statusBarVisibleIconSlots: Set<String> = emptySet(),
) {
    val availableFeatureCount: Int
        get() =
            features.count { definition ->
                definition.availability == FeatureAvailability.READY
            }

    val enabledFeatureCount: Int
        get() =
            features.count { definition ->
                definition.availability == FeatureAvailability.READY &&
                    when (definition.feature) {
                        EnhancementFeature.CORE_PATCH ->
                            settings.corePatchEnabled &&
                                settings.corePatchOptions.isNotEmpty()
                        else -> settings.isFeatureEnabled(definition.feature)
                    }
            }
}
