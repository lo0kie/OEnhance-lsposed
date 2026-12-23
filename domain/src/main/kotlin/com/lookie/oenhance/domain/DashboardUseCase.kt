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

    fun setFeatureEnabled(feature: EnhancementFeature, enabled: Boolean) {
        settingsRepository.setFeatureEnabled(feature, enabled)
    }

    fun setCorePatchOption(option: CorePatchOption, enabled: Boolean) {
        settingsRepository.setCorePatchOption(option, enabled)
    }

    fun setXiaobuSmartCornersEnabled(enabled: Boolean) {
        settingsRepository.setXiaobuSmartCornersEnabled(enabled)
    }

    fun setXiaobuCustomStyleEnabled(enabled: Boolean) {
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

    private fun snapshot(settings: com.lookie.oenhance.contract.EnhancementSettings): DashboardSnapshot =
        DashboardSnapshot(
            settings = settings,
            features = features,
            platform = platform,
        )
}
