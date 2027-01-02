package com.lookie.oenhance.domain

import com.lookie.oenhance.contract.AccentColor
import com.lookie.oenhance.contract.AppSelection
import com.lookie.oenhance.contract.AppSelectionKey
import com.lookie.oenhance.contract.AppSelectionMode
import com.lookie.oenhance.contract.AppLanguageMode
import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.DataActivityIndicatorTarget
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.HideCarrierSurface
import com.lookie.oenhance.contract.HideDesktopTextTarget
import com.lookie.oenhance.contract.HideNotificationTarget
import com.lookie.oenhance.contract.RemoveCountdownTarget
import com.lookie.oenhance.contract.ModuleRuntimeInfo
import com.lookie.oenhance.contract.PlatformInfo
import com.lookie.oenhance.contract.ThemeMode
import com.lookie.oenhance.contract.XiaobuFontWeightMode
import kotlinx.coroutines.flow.StateFlow

interface SettingsRepository {
    val settings: StateFlow<EnhancementSettings>

    fun setFeatureEnabled(feature: EnhancementFeature, enabled: Boolean)

    fun setHideCarrierSurfaces(hidden: Set<HideCarrierSurface>)

    fun setHideDataActivityIndicatorTargets(targets: Set<DataActivityIndicatorTarget>)

    fun setHideDesktopTextTargets(hidden: Set<HideDesktopTextTarget>)

    fun setHideNotificationTargets(targets: Set<HideNotificationTarget>)

    fun setRemoveCountdownTargets(targets: Set<RemoveCountdownTarget>)

    fun setCorePatchOption(option: CorePatchOption, enabled: Boolean)

    fun setXiaobuSmartCornersEnabled(enabled: Boolean)

    fun setXiaobuCustomStyleEnabled(enabled: Boolean)

    fun setXiaobuStyleOpacityPercent(percent: Int)

    fun setXiaobuStyleBlurRadiusPx(radiusPx: Int)

    fun setXiaobuFontWeightMode(mode: XiaobuFontWeightMode)

    fun setXiaobuFontWeight(weight: Int)

    fun setNetworkSpeedRefreshIntervalMs(intervalMs: Int)

    fun setFluidCloudAutoHideSeconds(seconds: Int)

    fun setNotificationCenterDateFormat(pattern: String)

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

    fun setHideModuleLauncherIconEnabled(enabled: Boolean)
    fun setUseFloatingBottomBarEnabled(enabled: Boolean)

    fun setVerboseLogEnabled(enabled: Boolean)

    fun setAppSelections(
        key: AppSelectionKey,
        selections: Set<AppSelection>,
    )

    fun setAppSelectionMode(
        key: AppSelectionKey,
        mode: AppSelectionMode,
    )

    fun replaceAll(settings: EnhancementSettings)

    fun reset()
}

fun interface SettingsPublisher {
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
