package com.lookie.oenhance.data

import android.content.Context
import com.lookie.oenhance.contract.AccentColor
import com.lookie.oenhance.contract.AppLanguage
import com.lookie.oenhance.contract.AppLanguageMode
import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.CURRENT_SCHEMA_VERSION
import com.lookie.oenhance.contract.DEFAULT_FONT_SIZE_PERCENT
import com.lookie.oenhance.contract.DEFAULT_UI_SCALE_PERCENT
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.KEY_ACCENT_COLOR
import com.lookie.oenhance.contract.KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_ENABLED
import com.lookie.oenhance.contract.KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_ENABLED
import com.lookie.oenhance.contract.KEY_ALLOW_SCREEN_CAPTURE_ENABLED
import com.lookie.oenhance.contract.KEY_APP_LANGUAGE
import com.lookie.oenhance.contract.KEY_DISABLE_THREE_FINGER_AI_MEMORY_ENABLED
import com.lookie.oenhance.contract.KEY_FONT_SIZE_PERCENT
import com.lookie.oenhance.contract.KEY_NETWORK_SPEED_REFRESH_1S_ENABLED
import com.lookie.oenhance.contract.KEY_REMOVE_VPN_NETWORK_WARNING_ENABLED
import com.lookie.oenhance.contract.KEY_REMOVE_HEARING_SAFETY_REMINDER_ENABLED
import com.lookie.oenhance.contract.KEY_REMOVE_INSTALLER_DOWNGRADE_RESTRICTION_ENABLED
import com.lookie.oenhance.contract.KEY_REMOVE_RECENT_SPLIT_SCREEN_ENABLED
import com.lookie.oenhance.contract.KEY_SHOW_RECENT_MEMORY_INFO_ENABLED
import com.lookie.oenhance.contract.KEY_SCHEMA_VERSION
import com.lookie.oenhance.contract.KEY_SKIP_INSTALLER_SCAN_ENABLED
import com.lookie.oenhance.contract.KEY_STATUS_BAR_SECONDS_ENABLED
import com.lookie.oenhance.contract.KEY_THEME_MODE
import com.lookie.oenhance.contract.KEY_UI_SCALE_PERCENT
import com.lookie.oenhance.contract.KEY_XIAOBU_CUSTOM_STYLE_ENABLED
import com.lookie.oenhance.contract.KEY_XIAOBU_MATERIAL_ENABLED
import com.lookie.oenhance.contract.KEY_XIAOBU_SMART_CORNERS_ENABLED
import com.lookie.oenhance.contract.KEY_XIAOBU_STYLE_BLUR_RADIUS_PX
import com.lookie.oenhance.contract.KEY_XIAOBU_STYLE_OPACITY_PERCENT
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.SETTINGS_PREFERENCES_NAME
import com.lookie.oenhance.contract.ThemeMode
import com.lookie.oenhance.contract.normalizeFontSizePercent
import com.lookie.oenhance.contract.normalizeUiScalePercent
import com.lookie.oenhance.contract.normalizeXiaobuStyleBlurRadiusPx
import com.lookie.oenhance.contract.normalizeXiaobuStyleOpacityPercent
import com.lookie.oenhance.domain.SettingsPublisher
import com.lookie.oenhance.domain.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SharedPreferencesSettingsRepository(
    context: Context,
    private val publisher: SettingsPublisher? = null,
) : SettingsRepository {
    private val preferences =
        context.applicationContext.getSharedPreferences(
            SETTINGS_PREFERENCES_NAME,
            Context.MODE_PRIVATE,
        )
    private val mutableSettings =
        MutableStateFlow(load())

    init {
        publisher?.publish(mutableSettings.value)
        OEnhanceLog.i("本地配置加载完成：schema=$CURRENT_SCHEMA_VERSION")
    }

    override val settings: StateFlow<EnhancementSettings> =
        mutableSettings.asStateFlow()

    override fun setFeatureEnabled(feature: EnhancementFeature, enabled: Boolean) {
        val key =
            when (feature) {
                EnhancementFeature.STATUS_BAR_SECONDS -> KEY_STATUS_BAR_SECONDS_ENABLED
                EnhancementFeature.SKIP_INSTALLER_SCAN -> KEY_SKIP_INSTALLER_SCAN_ENABLED
                EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION ->
                    KEY_REMOVE_INSTALLER_DOWNGRADE_RESTRICTION_ENABLED
                EnhancementFeature.NETWORK_SPEED_REFRESH_1S ->
                    KEY_NETWORK_SPEED_REFRESH_1S_ENABLED
                EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER ->
                    KEY_REMOVE_HEARING_SAFETY_REMINDER_ENABLED
                EnhancementFeature.REMOVE_VPN_NETWORK_WARNING ->
                    KEY_REMOVE_VPN_NETWORK_WARNING_ENABLED
                EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY ->
                    KEY_DISABLE_THREE_FINGER_AI_MEMORY_ENABLED
                EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW ->
                    KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_ENABLED
                EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN ->
                    KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_ENABLED
                EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN ->
                    KEY_REMOVE_RECENT_SPLIT_SCREEN_ENABLED
                EnhancementFeature.SHOW_RECENT_MEMORY_INFO ->
                    KEY_SHOW_RECENT_MEMORY_INFO_ENABLED
                EnhancementFeature.ALLOW_SCREEN_CAPTURE ->
                    KEY_ALLOW_SCREEN_CAPTURE_ENABLED
                EnhancementFeature.XIAOBU_MATERIAL ->
                    KEY_XIAOBU_MATERIAL_ENABLED
                else -> return
            }
        preferences
            .edit()
            .putBoolean(key, enabled)
            .putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
            .apply()
        mutableSettings.value =
            when (feature) {
                EnhancementFeature.STATUS_BAR_SECONDS ->
                    mutableSettings.value.copy(
                        statusBarSecondsEnabled = enabled,
                        schemaVersion = CURRENT_SCHEMA_VERSION,
                    )

                EnhancementFeature.SKIP_INSTALLER_SCAN ->
                    mutableSettings.value.copy(
                        skipInstallerScanEnabled = enabled,
                        schemaVersion = CURRENT_SCHEMA_VERSION,
                    )

                EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION ->
                    mutableSettings.value.copy(
                        removeInstallerDowngradeRestrictionEnabled = enabled,
                        schemaVersion = CURRENT_SCHEMA_VERSION,
                    )

                EnhancementFeature.NETWORK_SPEED_REFRESH_1S ->
                    mutableSettings.value.copy(
                        networkSpeedRefresh1sEnabled = enabled,
                        schemaVersion = CURRENT_SCHEMA_VERSION,
                    )

                EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER ->
                    mutableSettings.value.copy(
                        removeHearingSafetyReminderEnabled = enabled,
                        schemaVersion = CURRENT_SCHEMA_VERSION,
                    )

                EnhancementFeature.REMOVE_VPN_NETWORK_WARNING ->
                    mutableSettings.value.copy(
                        removeVpnNetworkWarningEnabled = enabled,
                        schemaVersion = CURRENT_SCHEMA_VERSION,
                    )

                EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY ->
                    mutableSettings.value.copy(
                        disableThreeFingerAiMemoryEnabled = enabled,
                        schemaVersion = CURRENT_SCHEMA_VERSION,
                    )

                EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW ->
                    mutableSettings.value.copy(
                        allowAllAppsFloatingWindowEnabled = enabled,
                        schemaVersion = CURRENT_SCHEMA_VERSION,
                    )

                EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN ->
                    mutableSettings.value.copy(
                        allowAllAppsSplitScreenEnabled = enabled,
                        schemaVersion = CURRENT_SCHEMA_VERSION,
                    )

                EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN ->
                    mutableSettings.value.copy(
                        removeRecentSplitScreenEnabled = enabled,
                        schemaVersion = CURRENT_SCHEMA_VERSION,
                    )

                EnhancementFeature.SHOW_RECENT_MEMORY_INFO ->
                    mutableSettings.value.copy(
                        showRecentMemoryInfoEnabled = enabled,
                        schemaVersion = CURRENT_SCHEMA_VERSION,
                    )

                EnhancementFeature.ALLOW_SCREEN_CAPTURE ->
                    mutableSettings.value.copy(
                        allowScreenCaptureEnabled = enabled,
                        schemaVersion = CURRENT_SCHEMA_VERSION,
                    )

                EnhancementFeature.XIAOBU_MATERIAL ->
                    mutableSettings.value.copy(
                        xiaobuMaterialEnabled = enabled,
                        schemaVersion = CURRENT_SCHEMA_VERSION,
                    )

                EnhancementFeature.CORE_PATCH ->
                    mutableSettings.value.copy(schemaVersion = CURRENT_SCHEMA_VERSION)
            }
        publishCurrent()
        OEnhanceLog.i("设置变更：feature=$feature, enabled=$enabled")
    }

    override fun setCorePatchOption(option: CorePatchOption, enabled: Boolean) {
        val updatedOptions =
            mutableSettings.value.corePatchOptions.toMutableSet().apply {
                if (enabled) {
                    add(option)
                } else {
                    remove(option)
                }
            }.toSet()
        preferences
            .edit()
            .putBoolean(option.preferenceKey, enabled)
            .putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
            .apply()
        mutableSettings.value =
            mutableSettings.value.copy(
                corePatchOptions = updatedOptions,
                schemaVersion = CURRENT_SCHEMA_VERSION,
            )
        publishCurrent()
        OEnhanceLog.i("Core Patch 设置变更：option=$option, enabled=$enabled")
    }

    override fun setXiaobuSmartCornersEnabled(enabled: Boolean) {
        preferences
            .edit()
            .putBoolean(KEY_XIAOBU_SMART_CORNERS_ENABLED, enabled)
            .putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
            .apply()
        mutableSettings.value =
            mutableSettings.value.copy(
                xiaobuSmartCornersEnabled = enabled,
                schemaVersion = CURRENT_SCHEMA_VERSION,
            )
        publishCurrent()
        OEnhanceLog.i("小布输入法智能圆角设置变更：enabled=$enabled")
    }

    override fun setXiaobuCustomStyleEnabled(enabled: Boolean) {
        preferences
            .edit()
            .putBoolean(KEY_XIAOBU_CUSTOM_STYLE_ENABLED, enabled)
            .putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
            .apply()
        mutableSettings.value =
            mutableSettings.value.copy(
                xiaobuCustomStyleEnabled = enabled,
                schemaVersion = CURRENT_SCHEMA_VERSION,
            )
        publishCurrent()
        OEnhanceLog.i("小布输入法自定义样式设置变更：enabled=$enabled")
    }

    override fun setXiaobuStyleOpacityPercent(percent: Int) {
        val normalized = normalizeXiaobuStyleOpacityPercent(percent)
        preferences
            .edit()
            .putInt(KEY_XIAOBU_STYLE_OPACITY_PERCENT, normalized)
            .putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
            .apply()
        mutableSettings.value =
            mutableSettings.value.copy(
                xiaobuStyleOpacityPercent = normalized,
                schemaVersion = CURRENT_SCHEMA_VERSION,
            )
        publishCurrent()
        OEnhanceLog.i(
            "小布输入法不透明度设置变更：value=" +
                if (normalized < 0) "follow_native" else "$normalized%",
        )
    }

    override fun setXiaobuStyleBlurRadiusPx(radiusPx: Int) {
        val normalized = normalizeXiaobuStyleBlurRadiusPx(radiusPx)
        preferences
            .edit()
            .putInt(KEY_XIAOBU_STYLE_BLUR_RADIUS_PX, normalized)
            .putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
            .apply()
        mutableSettings.value =
            mutableSettings.value.copy(
                xiaobuStyleBlurRadiusPx = normalized,
                schemaVersion = CURRENT_SCHEMA_VERSION,
            )
        publishCurrent()
        OEnhanceLog.i(
            "小布输入法模糊半径设置变更：value=" +
                if (normalized < 0) "follow_native" else "$normalized px",
        )
    }

    override fun setUiScalePercent(percent: Int) {
        val normalized = normalizeUiScalePercent(percent)
        preferences
            .edit()
            .putInt(KEY_UI_SCALE_PERCENT, normalized)
            .putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
            .apply()
        mutableSettings.value =
            mutableSettings.value.copy(
                uiScalePercent = normalized,
                schemaVersion = CURRENT_SCHEMA_VERSION,
            )
        OEnhanceLog.i("设置变更：uiScale=$normalized%")
    }

    override fun setFontSizePercent(percent: Int) {
        val normalized = normalizeFontSizePercent(percent)
        preferences
            .edit()
            .putInt(KEY_FONT_SIZE_PERCENT, normalized)
            .putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
            .apply()
        mutableSettings.value =
            mutableSettings.value.copy(
                fontSizePercent = normalized,
                schemaVersion = CURRENT_SCHEMA_VERSION,
            )
        OEnhanceLog.i("设置变更：fontSize=$normalized%")
    }

    override fun setThemeMode(mode: ThemeMode) {
        preferences
            .edit()
            .putString(KEY_THEME_MODE, mode.name)
            .putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
            .apply()
        mutableSettings.value =
            mutableSettings.value.copy(
                themeMode = mode,
                schemaVersion = CURRENT_SCHEMA_VERSION,
            )
        OEnhanceLog.i("设置变更：themeMode=$mode")
    }

    override fun setAccentColor(color: AccentColor) {
        preferences
            .edit()
            .putString(KEY_ACCENT_COLOR, color.name)
            .putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
            .apply()
        mutableSettings.value =
            mutableSettings.value.copy(
                accentColor = color,
                schemaVersion = CURRENT_SCHEMA_VERSION,
            )
        OEnhanceLog.i("设置变更：accentColor=$color")
    }

    override fun setLanguage(language: AppLanguageMode) {
        preferences
            .edit()
            .putString(KEY_APP_LANGUAGE, language.name)
            .putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
            .apply()
        mutableSettings.value =
            mutableSettings.value.copy(
                language = language,
                schemaVersion = CURRENT_SCHEMA_VERSION,
            )
        I18n.currentLanguage =
            when (language) {
                AppLanguageMode.SYSTEM -> systemAppLanguage()
                AppLanguageMode.ZH_CN -> AppLanguage.ZH_CN
            }
        OEnhanceLog.i("设置变更：language=$language")
    }

    override fun reset() {
        preferences.edit().clear().apply()
        mutableSettings.value = EnhancementSettings()
        OEnhanceLog.i("设置已重置为默认值")
        publishCurrent()
    }

    private fun load(): EnhancementSettings {
        val storedVersion = preferences.getInt(KEY_SCHEMA_VERSION, 0)
        val loaded =
            EnhancementSettings(
                statusBarSecondsEnabled =
                    if (storedVersion >= 2) {
                        preferences.getBoolean(KEY_STATUS_BAR_SECONDS_ENABLED, false)
                    } else {
                        false
                    },
                skipInstallerScanEnabled =
                    if (storedVersion >= 2) {
                        preferences.getBoolean(KEY_SKIP_INSTALLER_SCAN_ENABLED, false)
                    } else {
                        false
                    },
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
                    preferences.getBoolean(
                        KEY_DISABLE_THREE_FINGER_AI_MEMORY_ENABLED,
                        false,
                    ),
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
                    preferences.getBoolean(
                        KEY_REMOVE_RECENT_SPLIT_SCREEN_ENABLED,
                        false,
                    ),
                showRecentMemoryInfoEnabled =
                    preferences.getBoolean(
                        KEY_SHOW_RECENT_MEMORY_INFO_ENABLED,
                        false,
                    ),
                allowScreenCaptureEnabled =
                    preferences.getBoolean(
                        KEY_ALLOW_SCREEN_CAPTURE_ENABLED,
                        false,
                    ),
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
                uiScalePercent =
                    normalizeUiScalePercent(
                        preferences.getInt(
                            KEY_UI_SCALE_PERCENT,
                            DEFAULT_UI_SCALE_PERCENT,
                        ),
                    ),
                fontSizePercent =
                    normalizeFontSizePercent(
                        preferences.getInt(
                            KEY_FONT_SIZE_PERCENT,
                            DEFAULT_FONT_SIZE_PERCENT,
                        ),
                    ),
                themeMode =
                    preferences
                        .getString(KEY_THEME_MODE, null)
                        ?.let { stored ->
                            runCatching { ThemeMode.valueOf(stored) }.getOrNull()
                        } ?: ThemeMode.SYSTEM,
                accentColor =
                    preferences
                        .getString(KEY_ACCENT_COLOR, null)
                        ?.let { stored ->
                            runCatching { AccentColor.valueOf(stored) }.getOrNull()
                        } ?: AccentColor.SYSTEM,
                language =
                    preferences
                        .getString(KEY_APP_LANGUAGE, null)
                        ?.let { stored ->
                            runCatching { AppLanguageMode.valueOf(stored) }.getOrNull()
                        } ?: AppLanguageMode.SYSTEM,
                schemaVersion = CURRENT_SCHEMA_VERSION,
            )
        if (storedVersion != CURRENT_SCHEMA_VERSION) {
            preferences
                .edit()
                .putBoolean(KEY_STATUS_BAR_SECONDS_ENABLED, loaded.statusBarSecondsEnabled)
                .putBoolean(KEY_SKIP_INSTALLER_SCAN_ENABLED, loaded.skipInstallerScanEnabled)
                .putBoolean(
                    KEY_REMOVE_INSTALLER_DOWNGRADE_RESTRICTION_ENABLED,
                    loaded.removeInstallerDowngradeRestrictionEnabled,
                )
                .putBoolean(
                    KEY_NETWORK_SPEED_REFRESH_1S_ENABLED,
                    loaded.networkSpeedRefresh1sEnabled,
                )
                .putBoolean(
                    KEY_REMOVE_VPN_NETWORK_WARNING_ENABLED,
                    loaded.removeVpnNetworkWarningEnabled,
                )
                .putBoolean(
                    KEY_REMOVE_HEARING_SAFETY_REMINDER_ENABLED,
                    loaded.removeHearingSafetyReminderEnabled,
                )
                .putBoolean(
                    KEY_DISABLE_THREE_FINGER_AI_MEMORY_ENABLED,
                    loaded.disableThreeFingerAiMemoryEnabled,
                )
                .putBoolean(
                    KEY_ALLOW_ALL_APPS_FLOATING_WINDOW_ENABLED,
                    loaded.allowAllAppsFloatingWindowEnabled,
                )
                .putBoolean(
                    KEY_ALLOW_ALL_APPS_SPLIT_SCREEN_ENABLED,
                    loaded.allowAllAppsSplitScreenEnabled,
                )
                .putBoolean(
                    KEY_REMOVE_RECENT_SPLIT_SCREEN_ENABLED,
                    loaded.removeRecentSplitScreenEnabled,
                )
                .putBoolean(
                    KEY_SHOW_RECENT_MEMORY_INFO_ENABLED,
                    loaded.showRecentMemoryInfoEnabled,
                )
                .putBoolean(
                    KEY_ALLOW_SCREEN_CAPTURE_ENABLED,
                    loaded.allowScreenCaptureEnabled,
                )
                .putBoolean(
                    KEY_XIAOBU_MATERIAL_ENABLED,
                    loaded.xiaobuMaterialEnabled,
                )
                .putBoolean(
                    KEY_XIAOBU_SMART_CORNERS_ENABLED,
                    loaded.xiaobuSmartCornersEnabled,
                )
                .putBoolean(
                    KEY_XIAOBU_CUSTOM_STYLE_ENABLED,
                    loaded.xiaobuCustomStyleEnabled,
                )
                .putInt(
                    KEY_XIAOBU_STYLE_OPACITY_PERCENT,
                    loaded.xiaobuStyleOpacityPercent,
                )
                .putInt(
                    KEY_XIAOBU_STYLE_BLUR_RADIUS_PX,
                    loaded.xiaobuStyleBlurRadiusPx,
                )
                .apply {
                    CorePatchOption.entries.forEach { option ->
                        putBoolean(option.preferenceKey, loaded.isCorePatchEnabled(option))
                    }
                }
                .putInt(KEY_UI_SCALE_PERCENT, loaded.uiScalePercent)
                .putInt(KEY_FONT_SIZE_PERCENT, loaded.fontSizePercent)
                .putString(KEY_THEME_MODE, loaded.themeMode.name)
                .putString(KEY_ACCENT_COLOR, loaded.accentColor.name)
                .putString(KEY_APP_LANGUAGE, loaded.language.name)
                .putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
                .apply()
        }
        I18n.currentLanguage =
            when (loaded.language) {
                AppLanguageMode.SYSTEM -> systemAppLanguage()
                AppLanguageMode.ZH_CN -> AppLanguage.ZH_CN
            }
        return loaded
    }

    private fun systemAppLanguage(): AppLanguage =
        AppLanguage.ZH_CN

    private fun publishCurrent() {
        publisher?.publish(mutableSettings.value)
    }
}
