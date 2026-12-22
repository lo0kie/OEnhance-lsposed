package com.lookie.oenhance.domain

import com.lookie.oenhance.contract.AccentColor
import com.lookie.oenhance.contract.AppLanguageMode
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.PlatformInfo
import com.lookie.oenhance.contract.ThemeMode
import kotlinx.coroutines.flow.StateFlow

interface SettingsRepository {
    val settings: StateFlow<EnhancementSettings>

    fun setFeatureEnabled(feature: EnhancementFeature, enabled: Boolean)

    fun setUiScalePercent(percent: Int)

    fun setFontSizePercent(percent: Int)

    fun setThemeMode(mode: ThemeMode)

    fun setAccentColor(color: AccentColor)

    fun setLanguage(language: AppLanguageMode)

    fun reset()
}

interface SettingsPublisher {
    fun publish(settings: EnhancementSettings)
}

interface PlatformInspector {
    fun inspect(): PlatformInfo
}
