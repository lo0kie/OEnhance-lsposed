package com.lookie.oenhance.inject

import com.highcapable.yukihookapi.hook.xposed.preference.YukiHookPreferences
import com.lookie.oenhance.contract.CURRENT_SCHEMA_VERSION
import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_ENABLED
import com.lookie.oenhance.contract.KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_ENABLED
import com.lookie.oenhance.contract.KEY_ALLOW_SCREEN_CAPTURE_ENABLED
import com.lookie.oenhance.contract.KEY_DISABLE_THREE_FINGER_AI_MEMORY_ENABLED
import com.lookie.oenhance.contract.KEY_NETWORK_SPEED_REFRESH_1S_ENABLED
import com.lookie.oenhance.contract.KEY_REMOVE_VPN_NETWORK_WARNING_ENABLED
import com.lookie.oenhance.contract.KEY_REMOVE_HEARING_SAFETY_REMINDER_ENABLED
import com.lookie.oenhance.contract.KEY_REMOVE_INSTALLER_DOWNGRADE_RESTRICTION_ENABLED
import com.lookie.oenhance.contract.KEY_REMOVE_RECENT_SPLIT_SCREEN_ENABLED
import com.lookie.oenhance.contract.KEY_SHOW_RECENT_MEMORY_INFO_ENABLED
import com.lookie.oenhance.contract.KEY_SCHEMA_VERSION
import com.lookie.oenhance.contract.KEY_SKIP_INSTALLER_SCAN_ENABLED
import com.lookie.oenhance.contract.KEY_STATUS_BAR_SECONDS_ENABLED
import com.lookie.oenhance.contract.KEY_XIAOBU_CUSTOM_STYLE_ENABLED
import com.lookie.oenhance.contract.KEY_XIAOBU_MATERIAL_ENABLED
import com.lookie.oenhance.contract.KEY_XIAOBU_SMART_CORNERS_ENABLED
import com.lookie.oenhance.contract.KEY_XIAOBU_STYLE_BLUR_RADIUS_PX
import com.lookie.oenhance.contract.KEY_XIAOBU_STYLE_OPACITY_PERCENT
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.normalizeXiaobuStyleBlurRadiusPx
import com.lookie.oenhance.contract.normalizeXiaobuStyleOpacityPercent

internal class RemoteSettingsReader(
    private val preferences: YukiHookPreferences,
) {
    fun isAvailable(): Boolean = preferences.isAvailable

    fun snapshot(): EnhancementSettings {
        if (!preferences.isAvailable) {
            OEnhanceLog.w("YukiHook 偏好设置不可用，使用默认设置")
            return EnhancementSettings()
        }
        return EnhancementSettings(
            statusBarSecondsEnabled =
                preferences.getBoolean(KEY_STATUS_BAR_SECONDS_ENABLED, false),
            skipInstallerScanEnabled =
                preferences.getBoolean(KEY_SKIP_INSTALLER_SCAN_ENABLED, false),
            removeInstallerDowngradeRestrictionEnabled =
                preferences.getBoolean(
                    KEY_REMOVE_INSTALLER_DOWNGRADE_RESTRICTION_ENABLED,
                    false,
                ),
            networkSpeedRefresh1sEnabled =
                preferences.getBoolean(KEY_NETWORK_SPEED_REFRESH_1S_ENABLED, false),
            removeHearingSafetyReminderEnabled =
                preferences.getBoolean(
                    KEY_REMOVE_HEARING_SAFETY_REMINDER_ENABLED,
                    false,
                ),
            removeVpnNetworkWarningEnabled =
                preferences.getBoolean(KEY_REMOVE_VPN_NETWORK_WARNING_ENABLED, false),
            disableThreeFingerAiMemoryEnabled =
                preferences.getBoolean(KEY_DISABLE_THREE_FINGER_AI_MEMORY_ENABLED, false),
            allowAllAppsFloatingWindowEnabled =
                preferences.getBoolean(
                    KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_ENABLED,
                    false,
                ),
            allowAllAppsSplitScreenEnabled =
                preferences.getBoolean(
                    KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_ENABLED,
                    false,
                ),
            removeRecentSplitScreenEnabled =
                preferences.getBoolean(KEY_REMOVE_RECENT_SPLIT_SCREEN_ENABLED, false),
            showRecentMemoryInfoEnabled =
                preferences.getBoolean(KEY_SHOW_RECENT_MEMORY_INFO_ENABLED, false),
            allowScreenCaptureEnabled =
                preferences.getBoolean(KEY_ALLOW_SCREEN_CAPTURE_ENABLED, false),
            corePatchOptions =
                CorePatchOption.entries
                    .filter { option ->
                        preferences.getBoolean(option.preferenceKey, false)
                    }
                    .toSet(),
            xiaobuMaterialEnabled =
                preferences.getBoolean(KEY_XIAOBU_MATERIAL_ENABLED, false),
            xiaobuSmartCornersEnabled =
                preferences.getBoolean(
                    KEY_XIAOBU_SMART_CORNERS_ENABLED,
                    true,
                ),
            xiaobuCustomStyleEnabled =
                preferences.getBoolean(
                    KEY_XIAOBU_CUSTOM_STYLE_ENABLED,
                    true,
                ),
            xiaobuStyleOpacityPercent =
                normalizeXiaobuStyleOpacityPercent(
                    preferences.getInt(
                        KEY_XIAOBU_STYLE_OPACITY_PERCENT,
                        -1,
                    ),
                ),
            xiaobuStyleBlurRadiusPx =
                normalizeXiaobuStyleBlurRadiusPx(
                    preferences.getInt(KEY_XIAOBU_STYLE_BLUR_RADIUS_PX, -1),
                ),
            schemaVersion = preferences.getInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION),
        )
    }

    fun isEffective(feature: EnhancementFeature): Boolean =
        snapshot().isFeatureEnabled(feature)

    fun isAllowScreenCaptureEnabled(): Boolean =
        if (preferences.isAvailable) {
            preferences.getBoolean(KEY_ALLOW_SCREEN_CAPTURE_ENABLED, false)
        } else {
            false
        }

    fun isCorePatchEnabled(option: CorePatchOption): Boolean =
        if (preferences.isAvailable) {
            preferences.getBoolean(option.preferenceKey, false)
        } else {
            false
        }

    fun xiaobuMaterialSnapshot(): XiaobuMaterialSnapshot =
        if (!preferences.isAvailable) {
            XiaobuMaterialSnapshot()
        } else {
            XiaobuMaterialSnapshot(
                enabled =
                    preferences.getBoolean(
                        KEY_XIAOBU_MATERIAL_ENABLED,
                        false,
                    ),
                smartCornersEnabled =
                    preferences.getBoolean(
                        KEY_XIAOBU_SMART_CORNERS_ENABLED,
                        true,
                    ),
                customStyleEnabled =
                    preferences.getBoolean(
                        KEY_XIAOBU_CUSTOM_STYLE_ENABLED,
                        true,
                    ),
                styleOpacityPercent =
                    normalizeXiaobuStyleOpacityPercent(
                        preferences.getInt(
                            KEY_XIAOBU_STYLE_OPACITY_PERCENT,
                            -1,
                        ),
                    ),
                styleBlurRadiusPx =
                    normalizeXiaobuStyleBlurRadiusPx(
                        preferences.getInt(
                            KEY_XIAOBU_STYLE_BLUR_RADIUS_PX,
                            -1,
                        ),
                    ),
            )
        }
}

internal data class XiaobuMaterialSnapshot(
    val enabled: Boolean = false,
    val smartCornersEnabled: Boolean = true,
    val customStyleEnabled: Boolean = true,
    val styleOpacityPercent: Int = -1,
    val styleBlurRadiusPx: Int = -1,
)
