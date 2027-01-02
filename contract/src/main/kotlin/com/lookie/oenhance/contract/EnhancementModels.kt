package com.lookie.oenhance.contract

enum class EnhancementFeature {
    STATUS_BAR_SECONDS,
    STATUS_BAR_ICON_SORT,
    HIDE_STATUS_BAR_CARRIER,
    HIDE_DATA_ACTIVITY_INDICATOR,
    HIDE_DESKTOP_TEXT,
    HIDE_DESKTOP_APPS,
    HIDE_SELECTED_NOTIFICATIONS,
    NOTIFICATION_CENTER_DATE_FORMAT,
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
    ALLOW_ALL_APPS_CLONE,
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

enum class DataActivityIndicatorTarget {
    WIFI,
    BLUETOOTH,
    MOBILE_DATA,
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
    CHARGE_COMPLETE,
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
