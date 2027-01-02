package com.lookie.oenhance.data

import android.content.Context
import android.content.ComponentName
import android.content.SharedPreferences
import android.content.pm.PackageManager
import com.lookie.oenhance.contract.AccentColor
import com.lookie.oenhance.contract.AppLanguage
import com.lookie.oenhance.contract.AppLanguageMode
import com.lookie.oenhance.contract.AppSelection
import com.lookie.oenhance.contract.AppSelectionKey
import com.lookie.oenhance.contract.AppSelectionMode
import com.lookie.oenhance.contract.CURRENT_SCHEMA_VERSION
import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.DataActivityIndicatorTarget
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.HideCarrierSurface
import com.lookie.oenhance.contract.HideDesktopTextTarget
import com.lookie.oenhance.contract.HideNotificationTarget
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.RemoveCountdownTarget
import com.lookie.oenhance.contract.MODULE_PACKAGE
import com.lookie.oenhance.contract.KEY_SCHEMA_VERSION
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.SETTINGS_PREFERENCES_NAME
import com.lookie.oenhance.contract.SettingsCodec
import com.lookie.oenhance.contract.SettingsValueSource
import com.lookie.oenhance.contract.ThemeMode
import com.lookie.oenhance.contract.XiaobuFontWeightMode
import com.lookie.oenhance.domain.SettingsPublisher
import com.lookie.oenhance.domain.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SharedPreferencesSettingsRepository(
    context: Context,
    private val publisher: SettingsPublisher? = null,
) : SettingsRepository {
    private val appContext = context.applicationContext
    private val preferences =
        appContext.getSharedPreferences(
            SETTINGS_PREFERENCES_NAME,
            Context.MODE_PRIVATE,
        )
    private val mutableSettings =
        MutableStateFlow(
            runCatching { load() }
                .onFailure { error -> OEnhanceLog.w("本地设置读取失败，使用默认设置", error) }
                .getOrElse { EnhancementSettings() },
        )

    init {
        OEnhanceLog.setVerboseLoggingEnabled(mutableSettings.value.verboseLogEnabled)
        OEnhanceLog.i("本地配置加载完成：schema=$CURRENT_SCHEMA_VERSION")
    }

    fun syncInitialState() {
        publishCurrent()
        syncLauncherIconState(mutableSettings.value.hideModuleLauncherIconEnabled)
        OEnhanceLog.i("本地配置首次同步完成")
    }

    override val settings: StateFlow<EnhancementSettings> =
        mutableSettings.asStateFlow()

    override fun setFeatureEnabled(feature: EnhancementFeature, enabled: Boolean) {
        if (update { it.withFeatureEnabled(feature, enabled) }) {
            OEnhanceLog.i("设置变更：feature=$feature, enabled=$enabled")
        }
    }

    override fun setHideCarrierSurfaces(hidden: Set<HideCarrierSurface>) {
        if (update { it.withHideCarrierSurfaces(hidden) }) {
            OEnhanceLog.i(
                "运营商隐藏位置变更：" +
                    hidden.sortedBy(HideCarrierSurface::ordinal)
                        .joinToString(separator = ",") { surface -> surface.name },
            )
        }
    }

    override fun setHideDataActivityIndicatorTargets(
        targets: Set<DataActivityIndicatorTarget>,
    ) {
        if (update { it.withHideDataActivityIndicatorTargets(targets) }) {
            OEnhanceLog.i(
                "数据活动指示器隐藏项变更：" +
                    targets.sortedBy(DataActivityIndicatorTarget::ordinal)
                        .joinToString(separator = ",") { target -> target.name },
            )
        }
    }

    override fun setHideDesktopTextTargets(hidden: Set<HideDesktopTextTarget>) {
        if (update { it.withHideDesktopTextTargets(hidden) }) {
            OEnhanceLog.i(
                "桌面隐藏文字类型变更：" +
                    hidden.sortedBy(HideDesktopTextTarget::ordinal)
                        .joinToString(separator = ",") { target -> target.name },
            )
        }
    }

    override fun setCorePatchOption(option: CorePatchOption, enabled: Boolean) {
        if (update { it.withCorePatchOption(option, enabled) }) {
            OEnhanceLog.i("Core Patch 设置变更：option=$option, enabled=$enabled")
        }
    }

    override fun setHideNotificationTargets(targets: Set<HideNotificationTarget>) {
        if (update { it.withHideNotificationTargets(targets) }) {
            OEnhanceLog.i(
                "隐藏选中通知项变更：" +
                    targets.sortedBy(HideNotificationTarget::ordinal)
                        .joinToString(separator = ",") { target -> target.name },
            )
        }
    }

    override fun setRemoveCountdownTargets(targets: Set<RemoveCountdownTarget>) {
        if (update { it.withRemoveCountdownTargets(targets) }) {
            OEnhanceLog.i(
                "移除倒计时项变更：" +
                    targets.sortedBy(RemoveCountdownTarget::ordinal)
                        .joinToString(separator = ",") { target -> target.name },
            )
        }
    }

    override fun setXiaobuSmartCornersEnabled(enabled: Boolean) {
        if (update { it.copy(xiaobuSmartCornersEnabled = enabled) }) {
            OEnhanceLog.i("小布输入法智能圆角设置变更：enabled=$enabled")
        }
    }

    override fun setXiaobuCustomStyleEnabled(enabled: Boolean) {
        if (update { it.copy(xiaobuCustomStyleEnabled = enabled) }) {
            OEnhanceLog.i("小布输入法自定义样式设置变更：enabled=$enabled")
        }
    }

    override fun setXiaobuStyleOpacityPercent(percent: Int) {
        val normalized = update { it.copy(xiaobuStyleOpacityPercent = percent) }
        if (normalized) {
            val value = mutableSettings.value.xiaobuStyleOpacityPercent
            OEnhanceLog.i(
                "小布输入法不透明度设置变更：value=" +
                    if (value < 0) "follow_native" else "$value%",
            )
        }
    }

    override fun setXiaobuStyleBlurRadiusPx(radiusPx: Int) {
        if (update { it.copy(xiaobuStyleBlurRadiusPx = radiusPx) }) {
            val value = mutableSettings.value.xiaobuStyleBlurRadiusPx
            OEnhanceLog.i(
                "小布输入法模糊半径设置变更：value=" +
                    if (value < 0) "follow_native" else "$value px",
            )
        }
    }

    override fun setXiaobuFontWeightMode(mode: XiaobuFontWeightMode) {
        if (update { it.withXiaobuFontWeightMode(mode) }) {
            OEnhanceLog.i("小布输入法字重模式变更：$mode")
        }
    }

    override fun setXiaobuFontWeight(weight: Int) {
        if (update { it.copy(xiaobuFontWeight = weight) }) {
            OEnhanceLog.i("小布输入法字重变更：$weight")
        }
    }

    override fun setNetworkSpeedRefreshIntervalMs(intervalMs: Int) {
        if (update { it.copy(networkSpeedRefreshIntervalMs = intervalMs) }) {
            OEnhanceLog.i(
                "设置变更：networkSpeedRefreshIntervalMs=" +
                    "${mutableSettings.value.networkSpeedRefreshIntervalMs}",
            )
        }
    }

    override fun setFluidCloudAutoHideSeconds(seconds: Int) {
        if (update { it.copy(fluidCloudAutoHideSeconds = seconds) }) {
            OEnhanceLog.i(
                "设置变更：fluidCloudAutoHideSeconds=" +
                    "${mutableSettings.value.fluidCloudAutoHideSeconds}",
            )
        }
    }

    override fun setNotificationCenterDateFormat(pattern: String) {
        if (update { it.copy(notificationCenterDateFormat = pattern) }) {
            OEnhanceLog.i(
                "设置变更：notificationCenterDateFormat=" +
                    "${mutableSettings.value.notificationCenterDateFormat}",
            )
        }
    }

    override fun setUiScalePercent(percent: Int) {
        if (update { it.copy(uiScalePercent = percent) }) {
            OEnhanceLog.i(
                "设置变更：uiScale=${mutableSettings.value.uiScalePercent}%",
            )
        }
    }

    override fun setFontSizePercent(percent: Int) {
        if (update { it.copy(fontSizePercent = percent) }) {
            OEnhanceLog.i(
                "设置变更：fontSize=${mutableSettings.value.fontSizePercent}%",
            )
        }
    }

    override fun setStatusBarIconOrder(
        order: List<String>,
        movedSlots: Set<String>,
    ) {
        if (
            update {
                it.copy(
                    statusBarIconOrder = order,
                    statusBarIconMovedSlots = movedSlots,
                )
            }
        ) {
            OEnhanceLog.i(
                "状态栏图标排序设置变更：count=${mutableSettings.value.statusBarIconOrder.size}, " +
                    "moved=${mutableSettings.value.statusBarIconMovedSlots.size}",
            )
        }
    }

    override fun setStatusBarIconOnlyVisibleEnabled(enabled: Boolean) {
        if (update { it.copy(statusBarIconOnlyVisibleEnabled = enabled) }) {
            OEnhanceLog.i("状态栏图标排序仅显示当前图标：$enabled")
        }
    }

    override fun setStatusBarIconHidden(
        slot: String,
        hidden: Boolean,
    ) {
        if (
            update { settings ->
                val hiddenSlots = settings.statusBarIconHiddenSlots.toMutableSet()
                if (hidden) {
                    hiddenSlots.add(slot)
                } else {
                    hiddenSlots.remove(slot)
                }
                settings.copy(statusBarIconHiddenSlots = hiddenSlots)
            }
        ) {
            OEnhanceLog.i(
                "状态栏图标隐藏设置变更：slot=$slot, hidden=$hidden, " +
                    "count=${mutableSettings.value.statusBarIconHiddenSlots.size}",
            )
        }
    }

    override fun setThemeMode(mode: ThemeMode) {
        if (update { it.copy(themeMode = mode) }) {
            OEnhanceLog.i("设置变更：themeMode=$mode")
        }
    }

    override fun setAccentColor(color: AccentColor) {
        if (update { it.copy(accentColor = color) }) {
            OEnhanceLog.i("设置变更：accentColor=$color")
        }
    }

    override fun setLanguage(language: AppLanguageMode) {
        if (update { it.copy(language = language) }) {
            I18n.currentLanguage =
                when (language) {
                    AppLanguageMode.SYSTEM -> systemAppLanguage()
                    AppLanguageMode.ZH_CN -> AppLanguage.ZH_CN
                }
            OEnhanceLog.i("设置变更：language=$language")
        }
    }

    override fun setHideModuleFromRecentsEnabled(enabled: Boolean) {
        if (update { it.copy(hideModuleFromRecentsEnabled = enabled) }) {
            OEnhanceLog.i("设置变更：hideModuleFromRecents=$enabled")
        }
    }

    override fun setHideModuleLauncherIconEnabled(enabled: Boolean) {
        if (update { it.copy(hideModuleLauncherIconEnabled = enabled) }) {
            syncLauncherIconState(enabled)
            OEnhanceLog.i(
                "设置变更：hideModuleLauncherIcon=$enabled, 系统状态=${isLauncherIconHidden()}",
            )
        }
    }

    override fun setUseFloatingBottomBarEnabled(enabled: Boolean) {
        if (update { it.copy(useFloatingBottomBarEnabled = enabled) }) {
            OEnhanceLog.i("设置变更：useFloatingBottomBar=$enabled")
        }
    }

    override fun setVerboseLogEnabled(enabled: Boolean) {
        if (update { it.copy(verboseLogEnabled = enabled) }) {
            OEnhanceLog.i("设置变更：verboseLogEnabled=$enabled")
        }
    }

    private fun syncLauncherIconState(hidden: Boolean) {
        runCatching {
            val state =
                if (hidden) {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                }
            appContext.packageManager.setComponentEnabledSetting(
                launcherIconAlias(),
                state,
                PackageManager.DONT_KILL_APP,
            )
        }.onFailure { error ->
            OEnhanceLog.w("同步桌面图标组件状态失败：hidden=$hidden", error)
        }
    }

    private fun launcherIconAlias(): ComponentName =
        ComponentName(MODULE_PACKAGE, "com.lookie.oenhance.LauncherAlias")

    private fun isLauncherIconHidden(): Boolean =
        appContext.packageManager.getComponentEnabledSetting(launcherIconAlias()) ==
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED

    override fun setAppSelections(
        key: AppSelectionKey,
        selections: Set<AppSelection>,
    ) {
        if (update { it.withAppSelections(key, selections) }) {
            OEnhanceLog.i(
                "应用选择变更：key=${key.preferenceKey}, count=${selections.size}",
            )
        }
    }

    override fun setAppSelectionMode(
        key: AppSelectionKey,
        mode: AppSelectionMode,
    ) {
        if (update { it.withSelectionMode(key, mode) }) {
            OEnhanceLog.i(
                "应用范围模式变更：key=${key.preferenceKey}, mode=${mode.name}",
            )
        }
    }

    override fun replaceAll(settings: EnhancementSettings) {
        val current = mutableSettings.value
        val imported =
            settings.normalized().copy(revision = current.revision + 1)
        persist(imported)
        mutableSettings.value = imported
        OEnhanceLog.setVerboseLoggingEnabled(imported.verboseLogEnabled)
        I18n.currentLanguage =
            when (imported.language) {
                AppLanguageMode.SYSTEM -> systemAppLanguage()
                AppLanguageMode.ZH_CN -> AppLanguage.ZH_CN
            }
        syncLauncherIconState(imported.hideModuleLauncherIconEnabled)
        OEnhanceLog.i("设置已从配置文件导入：revision=${imported.revision}")
        publishCurrent()
    }

    override fun reset() {
        preferences.edit().clear().apply()
        val defaults =
            EnhancementSettings(
                revision = mutableSettings.value.revision + 1,
            )
        persist(defaults)
        mutableSettings.value = defaults
        OEnhanceLog.setVerboseLoggingEnabled(defaults.verboseLogEnabled)
        I18n.currentLanguage = systemAppLanguage()
        syncLauncherIconState(false)
        OEnhanceLog.i("设置已重置为默认值")
        publishCurrent()
    }

    private fun update(
        transform: (EnhancementSettings) -> EnhancementSettings,
    ): Boolean {
        val current = mutableSettings.value
        val candidate = transform(current).normalized()
        if (candidate == current) return false
        val updated = candidate.copy(revision = current.revision + 1)
        persist(updated)
        mutableSettings.value = updated
        OEnhanceLog.setVerboseLoggingEnabled(updated.verboseLogEnabled)
        publishCurrent()
        return true
    }

    private fun persist(settings: EnhancementSettings) {
        val encoded = SettingsCodec.encode(settings)
        val editor = preferences.edit()
        encoded.booleans.forEach(editor::putBoolean)
        encoded.ints.forEach(editor::putInt)
        encoded.longs.forEach(editor::putLong)
        encoded.strings.forEach(editor::putString)
        editor.apply()
    }

    private fun load(): EnhancementSettings {
        val storedVersion = preferences.getInt(KEY_SCHEMA_VERSION, 0)
        val loaded =
            SettingsCodec.decode(
                SharedPreferencesValueSource(preferences),
            )
        if (storedVersion != CURRENT_SCHEMA_VERSION) {
            persist(loaded)
        }
        I18n.currentLanguage =
            when (loaded.language) {
                AppLanguageMode.SYSTEM -> systemAppLanguage()
                AppLanguageMode.ZH_CN -> AppLanguage.ZH_CN
            }
        return loaded
    }

    private fun systemAppLanguage(): AppLanguage = AppLanguage.ZH_CN

    private fun publishCurrent() {
        publisher?.publish(mutableSettings.value)
    }
}

private class SharedPreferencesValueSource(
    private val preferences: SharedPreferences,
) : SettingsValueSource {
    override fun getBoolean(
        key: String,
        defaultValue: Boolean,
    ): Boolean = preferences.getBoolean(key, defaultValue)

    override fun getInt(
        key: String,
        defaultValue: Int,
    ): Int = preferences.getInt(key, defaultValue)

    override fun getLong(
        key: String,
        defaultValue: Long,
    ): Long = preferences.getLong(key, defaultValue)

    override fun getString(
        key: String,
        defaultValue: String?,
    ): String? = preferences.getString(key, defaultValue)
}
