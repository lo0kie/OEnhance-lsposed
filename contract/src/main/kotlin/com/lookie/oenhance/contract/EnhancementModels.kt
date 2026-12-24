package com.lookie.oenhance.contract

enum class EnhancementFeature {
    STATUS_BAR_SECONDS,
    STATUS_BAR_ICON_SORT,
    SKIP_INSTALLER_SCAN,
    REMOVE_INSTALLER_DOWNGRADE_RESTRICTION,
    NETWORK_SPEED_REFRESH_1S,
    REMOVE_HEARING_SAFETY_REMINDER,
    REMOVE_VPN_NETWORK_WARNING,
    DISABLE_THREE_FINGER_AI_MEMORY,
    ALLOW_ALL_APPS_FLOATING_WINDOW,
    ALLOW_ALL_APPS_SPLIT_SCREEN,
    REMOVE_RECENT_SPLIT_SCREEN,
    SHOW_RECENT_MEMORY_INFO,
    RECENT_APP_ICON_DETAILS,
    CORE_PATCH,
    ALLOW_SCREEN_CAPTURE,
    FORCE_DARK_ALL_APPS,
    XIAOBU_MATERIAL,
    DARK_SPLASH,
    ICON_STYLE,
}

enum class FeatureCategory {
    STATUS_BAR_AND_DISPLAY,
    INSTALLER_AND_SECURITY,
    MULTITASKING,
    SYSTEM_BEHAVIOR,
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
    SCREEN_CAPTURE_PAGE,
    XIAOBU_MATERIAL_PAGE,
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
    val skipInstallerScanEnabled: Boolean = false,
    val removeInstallerDowngradeRestrictionEnabled: Boolean = false,
    val networkSpeedRefresh1sEnabled: Boolean = false,
    val removeHearingSafetyReminderEnabled: Boolean = false,
    val removeVpnNetworkWarningEnabled: Boolean = false,
    val disableThreeFingerAiMemoryEnabled: Boolean = false,
    val allowAllAppsFloatingWindowEnabled: Boolean = false,
    val allowAllAppsSplitScreenEnabled: Boolean = false,
    val removeRecentSplitScreenEnabled: Boolean = false,
    val showRecentMemoryInfoEnabled: Boolean = false,
    val recentAppIconDetailsEnabled: Boolean = false,
    val allowScreenCaptureEnabled: Boolean = false,
    val forceDarkAllAppsEnabled: Boolean = false,
    val darkSplashEnabled: Boolean = false,
    val corePatchOptions: Set<CorePatchOption> = emptySet(),
    val xiaobuMaterialEnabled: Boolean = false,
    val xiaobuSmartCornersEnabled: Boolean = true,
    val xiaobuCustomStyleEnabled: Boolean = true,
    val xiaobuStyleOpacityPercent: Int = XIAOBU_STYLE_VALUE_FOLLOW_NATIVE,
    val xiaobuStyleBlurRadiusPx: Int = XIAOBU_STYLE_VALUE_FOLLOW_NATIVE,
    val uiScalePercent: Int = DEFAULT_UI_SCALE_PERCENT,
    val fontSizePercent: Int = DEFAULT_FONT_SIZE_PERCENT,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColor: AccentColor = AccentColor.SYSTEM,
    val language: AppLanguageMode = AppLanguageMode.SYSTEM,
    val hideModuleFromRecentsEnabled: Boolean = false,
    val revision: Long = 0,
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
) {
    fun isFeatureEnabled(feature: EnhancementFeature): Boolean =
        when (feature) {
            EnhancementFeature.STATUS_BAR_SECONDS -> statusBarSecondsEnabled
            EnhancementFeature.STATUS_BAR_ICON_SORT -> statusBarIconSortEnabled
            EnhancementFeature.SKIP_INSTALLER_SCAN -> skipInstallerScanEnabled
            EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION ->
                removeInstallerDowngradeRestrictionEnabled
            EnhancementFeature.NETWORK_SPEED_REFRESH_1S -> networkSpeedRefresh1sEnabled
            EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER ->
                removeHearingSafetyReminderEnabled
            EnhancementFeature.REMOVE_VPN_NETWORK_WARNING -> removeVpnNetworkWarningEnabled
            EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY ->
                disableThreeFingerAiMemoryEnabled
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
            EnhancementFeature.XIAOBU_MATERIAL -> xiaobuMaterialEnabled
            else -> false
        }

    fun isCorePatchEnabled(option: CorePatchOption): Boolean =
        option in corePatchOptions

    fun withFeatureEnabled(
        feature: EnhancementFeature,
        enabled: Boolean,
    ): EnhancementSettings =
        when (feature) {
            EnhancementFeature.STATUS_BAR_SECONDS ->
                copy(statusBarSecondsEnabled = enabled)
            EnhancementFeature.STATUS_BAR_ICON_SORT ->
                copy(statusBarIconSortEnabled = enabled)
            EnhancementFeature.SKIP_INSTALLER_SCAN ->
                copy(skipInstallerScanEnabled = enabled)
            EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION ->
                copy(removeInstallerDowngradeRestrictionEnabled = enabled)
            EnhancementFeature.NETWORK_SPEED_REFRESH_1S ->
                copy(networkSpeedRefresh1sEnabled = enabled)
            EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER ->
                copy(removeHearingSafetyReminderEnabled = enabled)
            EnhancementFeature.REMOVE_VPN_NETWORK_WARNING ->
                copy(removeVpnNetworkWarningEnabled = enabled)
            EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY ->
                copy(disableThreeFingerAiMemoryEnabled = enabled)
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
            EnhancementFeature.XIAOBU_MATERIAL ->
                copy(xiaobuMaterialEnabled = enabled)
            EnhancementFeature.CORE_PATCH -> this
            else -> this
        }

    fun withCorePatchOption(
        option: CorePatchOption,
        enabled: Boolean,
    ): EnhancementSettings {
        if (
            enabled &&
                option.requiredOptions.any { required -> required !in corePatchOptions }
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
        return copy(corePatchOptions = updated).normalized()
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
                    .filterTo(linkedSetOf()) { slot ->
                        val index = normalizedOrder.indexOf(slot)
                        index >= 0 &&
                            DEFAULT_STATUS_BAR_ICON_ORDER.indexOf(slot) != index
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
            uiScalePercent = normalizeUiScalePercent(uiScalePercent),
            fontSizePercent = normalizeFontSizePercent(fontSizePercent),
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
                            settings.corePatchOptions.isNotEmpty()
                        else -> settings.isFeatureEnabled(definition.feature)
                    }
            }
}
