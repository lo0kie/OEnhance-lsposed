package com.lookie.oenhance.contract

enum class EnhancementFeature {
    STATUS_BAR_SECONDS,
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
    CORE_PATCH,
    ALLOW_SCREEN_CAPTURE,
    XIAOBU_MATERIAL,
    DARK_SPLASH,
    ICON_STYLE,
}

enum class FeatureCategory {
    STATUS_BAR,
    INSTALLER,
    MULTITASKING,
    REMINDERS,
    GESTURES,
    CAPTURE,
    INPUT_METHOD,
    APPEARANCE,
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
)

data class EnhancementSettings(
    val statusBarSecondsEnabled: Boolean = false,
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
    val allowScreenCaptureEnabled: Boolean = false,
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
    val revision: Long = 0,
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
) {
    fun isFeatureEnabled(feature: EnhancementFeature): Boolean =
        when (feature) {
            EnhancementFeature.STATUS_BAR_SECONDS -> statusBarSecondsEnabled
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
            EnhancementFeature.ALLOW_SCREEN_CAPTURE -> allowScreenCaptureEnabled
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
            EnhancementFeature.ALLOW_SCREEN_CAPTURE ->
                copy(allowScreenCaptureEnabled = enabled)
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
        return copy(
            corePatchOptions = normalizedOptions,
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
    if (value in 0..100) value else XIAOBU_STYLE_VALUE_FOLLOW_NATIVE

fun normalizeXiaobuStyleBlurRadiusPx(value: Int): Int =
    if (value in 0..300) value else XIAOBU_STYLE_VALUE_FOLLOW_NATIVE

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
