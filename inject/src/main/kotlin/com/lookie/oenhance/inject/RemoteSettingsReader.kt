package com.lookie.oenhance.inject

import com.highcapable.yukihookapi.hook.xposed.preference.YukiHookPreferences
import com.lookie.oenhance.contract.CURRENT_SCHEMA_VERSION
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_ENABLED
import com.lookie.oenhance.contract.KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_ENABLED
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
import com.lookie.oenhance.contract.OEnhanceLog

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
            schemaVersion = preferences.getInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION),
        )
    }

    fun isEffective(feature: EnhancementFeature): Boolean =
        snapshot().isFeatureEnabled(feature)
}
