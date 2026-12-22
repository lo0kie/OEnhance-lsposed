package com.lookie.oenhance

import android.content.Context
import com.highcapable.yukihookapi.hook.factory.preferences
import com.highcapable.yukihookapi.hook.xposed.preference.YukiHookPreferences
import com.lookie.oenhance.contract.CURRENT_SCHEMA_VERSION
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
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.KEY_STATUS_BAR_SECONDS_ENABLED
import com.lookie.oenhance.contract.REMOTE_PREFERENCES_GROUP
import com.lookie.oenhance.domain.SettingsPublisher

class YukiHookRemoteSettingsPublisher(
    context: Context,
) : SettingsPublisher {
    private val preferences: YukiHookPreferences =
        context.applicationContext.preferences(REMOTE_PREFERENCES_GROUP)

    override fun publish(settings: EnhancementSettings) {
        OEnhanceLog.d { "远程配置发布请求：" +
            "statusBarSeconds=${settings.statusBarSecondsEnabled}, " +
            "skipInstallerScan=${settings.skipInstallerScanEnabled}, " +
            "removeInstallerDowngradeRestriction=" +
            "${settings.removeInstallerDowngradeRestrictionEnabled}, " +
            "networkSpeedRefresh1s=${settings.networkSpeedRefresh1sEnabled}, " +
            "removeHearingSafetyReminder=${settings.removeHearingSafetyReminderEnabled}, " +
            "removeVpnNetworkWarning=${settings.removeVpnNetworkWarningEnabled}, " +
            "disableThreeFingerAiMemory=${settings.disableThreeFingerAiMemoryEnabled}, " +
            "allowAllAppsFloatingWindow=${settings.allowAllAppsFloatingWindowEnabled}, " +
            "allowAllAppsSplitScreen=${settings.allowAllAppsSplitScreenEnabled}, " +
            "removeRecentSplitScreen=${settings.removeRecentSplitScreenEnabled}, " +
            "showRecentMemoryInfo=${settings.showRecentMemoryInfoEnabled}" }
        runCatching {
                preferences.edit {
                    putBoolean(KEY_STATUS_BAR_SECONDS_ENABLED, settings.statusBarSecondsEnabled)
                    putBoolean(KEY_SKIP_INSTALLER_SCAN_ENABLED, settings.skipInstallerScanEnabled)
                    putBoolean(
                        KEY_REMOVE_INSTALLER_DOWNGRADE_RESTRICTION_ENABLED,
                        settings.removeInstallerDowngradeRestrictionEnabled,
                    )
                    putBoolean(
                        KEY_NETWORK_SPEED_REFRESH_1S_ENABLED,
                        settings.networkSpeedRefresh1sEnabled,
                    )
                    putBoolean(
                        KEY_REMOVE_HEARING_SAFETY_REMINDER_ENABLED,
                        settings.removeHearingSafetyReminderEnabled,
                    )
                    putBoolean(
                        KEY_REMOVE_VPN_NETWORK_WARNING_ENABLED,
                        settings.removeVpnNetworkWarningEnabled,
                    )
                    putBoolean(
                        KEY_DISABLE_THREE_FINGER_AI_MEMORY_ENABLED,
                        settings.disableThreeFingerAiMemoryEnabled,
                    )
                    putBoolean(
                        KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_ENABLED,
                        settings.allowAllAppsFloatingWindowEnabled,
                    )
                    putBoolean(
                        KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_ENABLED,
                        settings.allowAllAppsSplitScreenEnabled,
                    )
                    putBoolean(
                        KEY_REMOVE_RECENT_SPLIT_SCREEN_ENABLED,
                        settings.removeRecentSplitScreenEnabled,
                    )
                    putBoolean(
                        KEY_SHOW_RECENT_MEMORY_INFO_ENABLED,
                        settings.showRecentMemoryInfoEnabled,
                    )
                    putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
                }
                OEnhanceLog.i("YukiHook 配置已发布")
            }
            .onFailure { OEnhanceLog.w("同步 YukiHook 配置失败", it) }
    }
}
