package com.lookie.oenhance.domain

import com.lookie.oenhance.contract.AccentColor
import com.lookie.oenhance.contract.AppLanguageMode
import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.DashboardSnapshot
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DashboardUseCase(
    private val settingsRepository: SettingsRepository,
    private val platformInspector: PlatformInspector,
    private val moduleScopeSource: ModuleScopeSource,
    private val featureCatalog: FeatureCatalog = FeatureCatalog(),
) {
    private val platform by lazy { platformInspector.inspect() }
    private val features by lazy { featureCatalog.all() }

    init {
        OEnhanceLog.i("仪表盘用例初始化：features=${features.size}")
    }

    fun observe(): Flow<DashboardSnapshot> =
        settingsRepository.settings.map(::snapshot)
            .also { OEnhanceLog.d { "观察设置变化流" } }

    fun current(): DashboardSnapshot =
        snapshot(settingsRepository.settings.value)

    fun setFeatureEnabled(
        feature: EnhancementFeature,
        enabled: Boolean,
    ): FeatureMutationResult =
        applyFeatureEnable(feature, enabled) {
            settingsRepository.setFeatureEnabled(feature, enabled)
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

    fun setUiScalePercent(percent: Int) {
        settingsRepository.setUiScalePercent(percent)
    }

    fun setFontSizePercent(percent: Int) {
        settingsRepository.setFontSizePercent(percent)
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

    fun reset() {
        settingsRepository.reset()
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

    private fun snapshot(settings: com.lookie.oenhance.contract.EnhancementSettings): DashboardSnapshot =
        DashboardSnapshot(
            settings = settings,
            features = features,
            platform = platform,
        )
}
