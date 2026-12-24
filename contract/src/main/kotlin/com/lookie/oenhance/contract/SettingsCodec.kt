package com.lookie.oenhance.contract

interface SettingsValueSource {
    fun getBoolean(
        key: String,
        defaultValue: Boolean,
    ): Boolean

    fun getInt(
        key: String,
        defaultValue: Int,
    ): Int

    fun getLong(
        key: String,
        defaultValue: Long,
    ): Long

    fun getString(
        key: String,
        defaultValue: String?,
    ): String?
}

data class EncodedSettings(
    val booleans: Map<String, Boolean>,
    val ints: Map<String, Int>,
    val longs: Map<String, Long>,
    val strings: Map<String, String?>,
)

object SettingsCodec {
    const val CURRENT_WIRE_SCHEMA_VERSION = 2
    const val KEY_SETTINGS_REVISION = "settings_revision"
    const val KEY_WIRE_SCHEMA_VERSION = "hook_wire_schema_version"

    fun isSupportedWireVersion(version: Int): Boolean =
        version in 0..CURRENT_WIRE_SCHEMA_VERSION

    fun decode(source: SettingsValueSource): EnhancementSettings {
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
            removeHearingSafetyReminderEnabled =
                source.getBoolean(
                    KEY_REMOVE_HEARING_SAFETY_REMINDER_ENABLED,
                    false,
                ),
            removeVpnNetworkWarningEnabled =
                source.getBoolean(KEY_REMOVE_VPN_NETWORK_WARNING_ENABLED, false),
            disableThreeFingerAiMemoryEnabled =
                source.getBoolean(
                    KEY_DISABLE_THREE_FINGER_AI_MEMORY_ENABLED,
                    false,
                ),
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
            corePatchOptions =
                CorePatchOption.entries
                    .filter { option ->
                        source.getBoolean(option.preferenceKey, false)
                    }.toSet(),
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
            revision = source.getLong(KEY_SETTINGS_REVISION, 0),
            schemaVersion = CURRENT_SCHEMA_VERSION,
        ).normalized()
    }

    fun encode(settings: EnhancementSettings): EncodedSettings {
        val normalized = settings.normalized()
        val booleans =
            linkedMapOf(
                KEY_STATUS_BAR_SECONDS_ENABLED to
                    normalized.statusBarSecondsEnabled,
                KEY_STATUS_BAR_ICON_SORT_ENABLED to
                    normalized.statusBarIconSortEnabled,
                KEY_STATUS_BAR_ICON_ONLY_VISIBLE_ENABLED to
                    normalized.statusBarIconOnlyVisibleEnabled,
                KEY_SKIP_INSTALLER_SCAN_ENABLED to
                    normalized.skipInstallerScanEnabled,
                KEY_REMOVE_INSTALLER_DOWNGRADE_RESTRICTION_ENABLED to
                    normalized.removeInstallerDowngradeRestrictionEnabled,
                KEY_NETWORK_SPEED_REFRESH_1S_ENABLED to
                    normalized.networkSpeedRefresh1sEnabled,
                KEY_REMOVE_HEARING_SAFETY_REMINDER_ENABLED to
                    normalized.removeHearingSafetyReminderEnabled,
                KEY_REMOVE_VPN_NETWORK_WARNING_ENABLED to
                    normalized.removeVpnNetworkWarningEnabled,
                KEY_DISABLE_THREE_FINGER_AI_MEMORY_ENABLED to
                    normalized.disableThreeFingerAiMemoryEnabled,
                KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_ENABLED to
                    normalized.allowAllAppsFloatingWindowEnabled,
                KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_ENABLED to
                    normalized.allowAllAppsSplitScreenEnabled,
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
                KEY_XIAOBU_MATERIAL_ENABLED to normalized.xiaobuMaterialEnabled,
                KEY_XIAOBU_SMART_CORNERS_ENABLED to
                    normalized.xiaobuSmartCornersEnabled,
                KEY_XIAOBU_CUSTOM_STYLE_ENABLED to
                    normalized.xiaobuCustomStyleEnabled,
                KEY_HIDE_MODULE_FROM_RECENTS_ENABLED to
                    normalized.hideModuleFromRecentsEnabled,
            )
        CorePatchOption.entries.forEach { option ->
            booleans[option.preferenceKey] =
                normalized.isCorePatchEnabled(option)
        }
        return EncodedSettings(
            booleans = booleans,
            ints =
                linkedMapOf(
                    KEY_XIAOBU_STYLE_OPACITY_PERCENT to
                        normalized.xiaobuStyleOpacityPercent,
                    KEY_XIAOBU_STYLE_BLUR_RADIUS_PX to
                        normalized.xiaobuStyleBlurRadiusPx,
                    KEY_UI_SCALE_PERCENT to normalized.uiScalePercent,
                    KEY_FONT_SIZE_PERCENT to normalized.fontSizePercent,
                    KEY_SCHEMA_VERSION to CURRENT_SCHEMA_VERSION,
                ),
            longs = linkedMapOf(KEY_SETTINGS_REVISION to normalized.revision),
            strings =
                linkedMapOf(
                    KEY_THEME_MODE to normalized.themeMode.name,
                    KEY_ACCENT_COLOR to normalized.accentColor.name,
                    KEY_APP_LANGUAGE to normalized.language.name,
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
                ),
        )
    }

    fun encodeForHooks(settings: EnhancementSettings): EncodedSettings {
        val encoded = encode(settings)
        return EncodedSettings(
            booleans =
                encoded.booleans.filterKeys { key ->
                    key != KEY_HIDE_MODULE_FROM_RECENTS_ENABLED &&
                        key != KEY_STATUS_BAR_ICON_ONLY_VISIBLE_ENABLED
                },
            ints =
                encoded.ints.filterKeys { key ->
                    key == KEY_XIAOBU_STYLE_OPACITY_PERCENT ||
                        key == KEY_XIAOBU_STYLE_BLUR_RADIUS_PX ||
                        key == KEY_SCHEMA_VERSION
                },
            longs = encoded.longs,
            strings =
                linkedMapOf(
                    KEY_STATUS_BAR_ICON_ORDER to
                        encoded.strings[KEY_STATUS_BAR_ICON_ORDER],
                    KEY_STATUS_BAR_ICON_HIDDEN to
                        encoded.strings[KEY_STATUS_BAR_ICON_HIDDEN],
                ),
        )
    }

    private inline fun <reified T : Enum<T>> SettingsValueSource.enumValue(
        key: String,
        defaultValue: T,
    ): T =
        getString(key, null)
            ?.let { stored ->
                runCatching { enumValueOf<T>(stored) }.getOrNull()
            } ?: defaultValue
}
