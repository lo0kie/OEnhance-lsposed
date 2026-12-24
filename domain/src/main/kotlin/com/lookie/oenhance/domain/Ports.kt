package com.lookie.oenhance.domain

import com.lookie.oenhance.contract.AccentColor
import com.lookie.oenhance.contract.AppLanguageMode
import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.ModuleRuntimeInfo
import com.lookie.oenhance.contract.PlatformInfo
import com.lookie.oenhance.contract.ThemeMode
import kotlinx.coroutines.flow.StateFlow

interface SettingsRepository {
    val settings: StateFlow<EnhancementSettings>

    fun setFeatureEnabled(feature: EnhancementFeature, enabled: Boolean)

    fun setCorePatchOption(option: CorePatchOption, enabled: Boolean)

    fun setXiaobuSmartCornersEnabled(enabled: Boolean)

    fun setXiaobuCustomStyleEnabled(enabled: Boolean)

    fun setXiaobuStyleOpacityPercent(percent: Int)

    fun setXiaobuStyleBlurRadiusPx(radiusPx: Int)

    fun setUiScalePercent(percent: Int)

    fun setFontSizePercent(percent: Int)

    fun setStatusBarIconOrder(
        order: List<String>,
        movedSlots: Set<String> = emptySet(),
    )

    fun setStatusBarIconOnlyVisibleEnabled(enabled: Boolean)

    fun setStatusBarIconHidden(
        slot: String,
        hidden: Boolean,
    )

    fun setThemeMode(mode: ThemeMode)

    fun setAccentColor(color: AccentColor)

    fun setLanguage(language: AppLanguageMode)

    fun setHideModuleFromRecentsEnabled(enabled: Boolean)

    fun reset()
}

interface SettingsPublisher {
    fun publish(settings: EnhancementSettings)
}

interface PlatformInspector {
    fun inspect(): PlatformInfo
}

fun interface ModuleRuntimeSource {
    fun read(): ModuleRuntimeInfo
}

interface StatusBarVisibleIconsSource {
    val slots: StateFlow<Set<String>>
}
