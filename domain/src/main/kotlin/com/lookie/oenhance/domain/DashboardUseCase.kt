package com.lookie.oenhance.domain

import com.lookie.oenhance.contract.AccentColor
import com.lookie.oenhance.contract.AppSelection
import com.lookie.oenhance.contract.AppSelectionKey
import com.lookie.oenhance.contract.AppSelectionMode
import com.lookie.oenhance.contract.AppLanguageMode
import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.DataActivityIndicatorTarget
import com.lookie.oenhance.contract.DashboardSnapshot
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.HideCarrierSurface
import com.lookie.oenhance.contract.HideDesktopTextTarget
import com.lookie.oenhance.contract.HideNotificationTarget
import com.lookie.oenhance.contract.RemoveCountdownTarget
import com.lookie.oenhance.contract.LsposedScope
import com.lookie.oenhance.contract.ModuleRuntimeInfo
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.PlatformInfo
import com.lookie.oenhance.contract.ThemeMode
import com.lookie.oenhance.contract.XiaobuFontWeightMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine

class DashboardUseCase(
    private val settingsRepository: SettingsRepository,
    private val platformInspector: PlatformInspector,
    private val moduleScopeSource: ModuleScopeSource,
    private val moduleScopeManager: ModuleScopeManager? = null,
    private val featureCatalog: FeatureCatalog = FeatureCatalog(),
    private val moduleRuntimeSource: ModuleRuntimeSource =
        ModuleRuntimeSource { ModuleRuntimeInfo() },
    private val statusBarVisibleIconsSource: StatusBarVisibleIconsSource =
        object : StatusBarVisibleIconsSource {
            override val slots: StateFlow<Set<String>> =
                MutableStateFlow(emptySet())
        },
) {
    private val platform = MutableStateFlow(PlatformInfo())
    private val features by lazy { featureCatalog.all() }
    private val moduleRuntime = MutableStateFlow(ModuleRuntimeInfo())
    private val moduleScope = MutableStateFlow(ModuleScopeSnapshot.unavailable)

    val statusBarVisibleIconSlots: StateFlow<Set<String>>
        get() = statusBarVisibleIconsSource.slots

    fun observe(): Flow<DashboardSnapshot> =
        combine(
            settingsRepository.settings,
            platform,
            moduleRuntime,
            moduleScope,
            ::snapshot,
        )
            .also { OEnhanceLog.d { "观察设置变化流" } }

    fun current(): DashboardSnapshot =
        snapshot(
            settings = settingsRepository.settings.value,
            platform = platform.value,
            runtime = moduleRuntime.value,
            scope = moduleScope.value,
        )

    fun refreshPlatform() {
        val info =
            runCatching(platformInspector::inspect)
                .onFailure { error ->
                    OEnhanceLog.w("读取设备环境失败", error)
                }
                .getOrNull()
                ?: return
        platform.value = info
    }

    fun refreshModuleRuntime() {
        moduleRuntime.value = readModuleRuntime()
    }

    fun refreshModuleScope(): ModuleScopeSnapshot {
        val snapshot = readModuleScope()
        moduleScope.value = snapshot
        return snapshot
    }

    fun requestScopes(
        scopes: Collection<LsposedScope>,
        onResult: (Boolean) -> Unit = {},
    ): Boolean {
        val manager = moduleScopeManager ?: return false
        return manager.requestScopes(scopes) { success ->
            if (success) {
                refreshModuleScope()
            }
            onResult(success)
        }
    }

    fun setFeatureEnabled(
        feature: EnhancementFeature,
        enabled: Boolean,
    ): FeatureMutationResult =
        applyFeatureEnable(feature, enabled) {
            settingsRepository.setFeatureEnabled(feature, enabled)
        }

    fun setHideCarrierSurfaces(hidden: Set<HideCarrierSurface>) {
        settingsRepository.setHideCarrierSurfaces(hidden)
    }

    fun setHideDataActivityIndicatorTargets(
        targets: Set<DataActivityIndicatorTarget>,
    ) {
        settingsRepository.setHideDataActivityIndicatorTargets(targets)
    }

    fun setHideDesktopTextTargets(hidden: Set<HideDesktopTextTarget>) {
        settingsRepository.setHideDesktopTextTargets(hidden)
    }

    fun setHideNotificationTargets(targets: Set<HideNotificationTarget>) {
        settingsRepository.setHideNotificationTargets(targets)
    }

    fun setRemoveCountdownTargets(targets: Set<RemoveCountdownTarget>) {
        settingsRepository.setRemoveCountdownTargets(targets)
    }

    fun setCorePatchOption(
        option: CorePatchOption,
        enabled: Boolean,
    ): FeatureMutationResult =
        applyFeatureEnable(EnhancementFeature.CORE_PATCH, enabled) {
            settingsRepository.setCorePatchOption(option, enabled)
        }

    fun setXiaobuSmartCornersEnabled(enabled: Boolean): FeatureMutationResult =
        applyFeatureEnable(EnhancementFeature.XIAOBU_MATERIAL, enabled) {
            settingsRepository.setXiaobuSmartCornersEnabled(enabled)
        }

    fun setXiaobuCustomStyleEnabled(enabled: Boolean): FeatureMutationResult =
        applyFeatureEnable(EnhancementFeature.XIAOBU_MATERIAL, enabled) {
            settingsRepository.setXiaobuCustomStyleEnabled(enabled)
        }

    fun setXiaobuStyleOpacityPercent(percent: Int) {
        settingsRepository.setXiaobuStyleOpacityPercent(percent)
    }

    fun setXiaobuStyleBlurRadiusPx(radiusPx: Int) {
        settingsRepository.setXiaobuStyleBlurRadiusPx(radiusPx)
    }

    fun setXiaobuFontWeightMode(
        mode: XiaobuFontWeightMode,
    ): FeatureMutationResult =
        applyFeatureEnable(
            EnhancementFeature.XIAOBU_FONT_WEIGHT,
            mode != XiaobuFontWeightMode.OFF,
        ) {
            settingsRepository.setXiaobuFontWeightMode(mode)
        }

    fun setXiaobuFontWeight(weight: Int) {
        settingsRepository.setXiaobuFontWeight(weight)
    }

    fun setNetworkSpeedRefreshIntervalMs(intervalMs: Int) {
        settingsRepository.setNetworkSpeedRefreshIntervalMs(intervalMs)
    }

    fun setFluidCloudAutoHideSeconds(seconds: Int) {
        settingsRepository.setFluidCloudAutoHideSeconds(seconds)
    }

    fun setNotificationCenterDateFormat(pattern: String) {
        settingsRepository.setNotificationCenterDateFormat(pattern)
    }

    fun setUiScalePercent(percent: Int) {
        settingsRepository.setUiScalePercent(percent)
    }

    fun setFontSizePercent(percent: Int) {
        settingsRepository.setFontSizePercent(percent)
    }

    fun setStatusBarIconOrder(
        order: List<String>,
        movedSlots: Set<String> = emptySet(),
    ) {
        settingsRepository.setStatusBarIconOrder(order, movedSlots)
    }

    fun setStatusBarIconOnlyVisibleEnabled(enabled: Boolean) {
        settingsRepository.setStatusBarIconOnlyVisibleEnabled(enabled)
    }

    fun setStatusBarIconHidden(
        slot: String,
        hidden: Boolean,
    ) {
        settingsRepository.setStatusBarIconHidden(slot, hidden)
    }

    fun setThemeMode(mode: ThemeMode) {
        settingsRepository.setThemeMode(mode)
    }

    fun setAccentColor(color: AccentColor) {
        settingsRepository.setAccentColor(color)
    }

    fun setLanguage(language: AppLanguageMode) {
        settingsRepository.setLanguage(language)
    }

    fun setHideModuleFromRecentsEnabled(enabled: Boolean) {
        settingsRepository.setHideModuleFromRecentsEnabled(enabled)
    }

    fun setUseFloatingBottomBarEnabled(enabled: Boolean) {
        settingsRepository.setUseFloatingBottomBarEnabled(enabled)
    }

    fun setHideModuleLauncherIconEnabled(enabled: Boolean) {
        settingsRepository.setHideModuleLauncherIconEnabled(enabled)
    }

    fun setVerboseLogEnabled(enabled: Boolean) {
        settingsRepository.setVerboseLogEnabled(enabled)
    }

    fun setAppSelections(
        key: AppSelectionKey,
        selections: Set<AppSelection>,
    ) {
        settingsRepository.setAppSelections(key, selections)
    }

    fun setAppSelectionMode(
        key: AppSelectionKey,
        mode: AppSelectionMode,
    ) {
        settingsRepository.setAppSelectionMode(key, mode)
    }

    fun reset() {
        settingsRepository.reset()
    }

    fun importSettings(settings: EnhancementSettings) {
        settingsRepository.replaceAll(settings)
    }

    private inline fun applyFeatureEnable(
        feature: EnhancementFeature,
        enabled: Boolean,
        applyChange: () -> Unit,
    ): FeatureMutationResult {
        if (enabled) {
            val requiredScopes =
                features
                    .first { definition -> definition.feature == feature }
                    .requiredScopes
            if (requiredScopes.isNotEmpty()) {
                val snapshot =
                    runCatching { moduleScopeSource.read() }
                        .getOrElse { error ->
                            OEnhanceLog.w(
                                "读取 YukiHook 模块作用域失败：${feature.name}",
                                error,
                            )
                            return FeatureMutationResult.ScopeQueryUnavailable
                        }
                if (!snapshot.available) {
                    OEnhanceLog.w(
                        "拒绝启用 ${feature.name}：YukiHook 无法读取当前模块作用域",
                    )
                    return FeatureMutationResult.ScopeQueryUnavailable
                }
                val missingScopes =
                    requiredScopes.filterNot { scope ->
                        scope in snapshot.selectedScopes
                    }.toSet()
                if (missingScopes.isNotEmpty()) {
                    OEnhanceLog.w(
                        "拒绝启用 ${feature.name}：缺少作用域 " +
                            missingScopes.joinToString { it.identifier },
                    )
                    return FeatureMutationResult.MissingScopes(missingScopes)
                }
            }
        }
        applyChange()
        return FeatureMutationResult.Applied
    }

    private fun readModuleRuntime(): ModuleRuntimeInfo =
        runCatching(moduleRuntimeSource::read)
            .getOrElse { error ->
                OEnhanceLog.w("读取 YukiHook 运行环境失败", error)
                ModuleRuntimeInfo()
            }

    private fun readModuleScope(): ModuleScopeSnapshot =
        runCatching(moduleScopeSource::read)
            .getOrElse { error ->
                OEnhanceLog.w("读取 YukiHook 模块作用域失败", error)
                ModuleScopeSnapshot.unavailable
            }

    private fun snapshot(
        settings: EnhancementSettings,
        platform: PlatformInfo,
        runtime: ModuleRuntimeInfo,
        scope: ModuleScopeSnapshot,
    ): DashboardSnapshot =
        DashboardSnapshot(
            settings = settings,
            features = features,
            platform = platform,
            moduleRuntime = runtime,
            scopePackages = scope.selectedPackages,
        )
}
