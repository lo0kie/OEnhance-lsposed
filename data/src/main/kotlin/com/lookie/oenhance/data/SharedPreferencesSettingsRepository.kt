package com.lookie.oenhance.data

import android.content.Context
import android.content.SharedPreferences
import com.lookie.oenhance.contract.AccentColor
import com.lookie.oenhance.contract.AppLanguage
import com.lookie.oenhance.contract.AppLanguageMode
import com.lookie.oenhance.contract.CURRENT_SCHEMA_VERSION
import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.KEY_SCHEMA_VERSION
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.SETTINGS_PREFERENCES_NAME
import com.lookie.oenhance.contract.SettingsCodec
import com.lookie.oenhance.contract.SettingsValueSource
import com.lookie.oenhance.contract.ThemeMode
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
        if (update { it.withFeatureEnabled(feature, enabled) }) {
            OEnhanceLog.i("设置变更：feature=$feature, enabled=$enabled")
        }
    }

    override fun setCorePatchOption(option: CorePatchOption, enabled: Boolean) {
        if (update { it.withCorePatchOption(option, enabled) }) {
            OEnhanceLog.i("Core Patch 设置变更：option=$option, enabled=$enabled")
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

    override fun reset() {
        preferences.edit().clear().apply()
        val defaults =
            EnhancementSettings(
                revision = mutableSettings.value.revision + 1,
            )
        persist(defaults)
        mutableSettings.value = defaults
        I18n.currentLanguage = systemAppLanguage()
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
