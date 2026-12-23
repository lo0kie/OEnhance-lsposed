package com.lookie.oenhance.domain

import com.lookie.oenhance.contract.AccentColor
import com.lookie.oenhance.contract.AppLanguageMode
import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.FeatureAvailability
import com.lookie.oenhance.contract.FeatureCategory
import com.lookie.oenhance.contract.PlatformInfo
import com.lookie.oenhance.contract.ThemeMode
import com.lookie.oenhance.contract.normalizeFontSizePercent
import com.lookie.oenhance.contract.normalizeUiScalePercent
import com.lookie.oenhance.contract.normalizeXiaobuStyleBlurRadiusPx
import com.lookie.oenhance.contract.normalizeXiaobuStyleOpacityPercent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardUseCaseTest {
    private val repository = FakeSettingsRepository()
    private val platform =
        PlatformInfo(
            manufacturer = "OnePlus",
            model = "PLK110",
            androidVersion = "17",
            sdkInt = 37,
            displayId = "TEST",
            kernelVersion = "6.12",
            appVersion = "0.1.0",
        )

    @Test
    fun `catalog exposes distinct features`() {
        val features = FeatureCatalog().all().map { it.feature }

        assertEquals(features.size, features.distinct().size)
        assertEquals(
            setOf(
                EnhancementFeature.STATUS_BAR_SECONDS,
                EnhancementFeature.SKIP_INSTALLER_SCAN,
                EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION,
                EnhancementFeature.NETWORK_SPEED_REFRESH_1S,
                EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER,
                EnhancementFeature.REMOVE_VPN_NETWORK_WARNING,
                EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY,
                EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW,
                EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN,
                EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN,
                EnhancementFeature.SHOW_RECENT_MEMORY_INFO,
                EnhancementFeature.CORE_PATCH,
                EnhancementFeature.ALLOW_SCREEN_CAPTURE,
                EnhancementFeature.XIAOBU_MATERIAL,
                EnhancementFeature.DARK_SPLASH,
                EnhancementFeature.ICON_STYLE,
            ),
            features.toSet(),
        )
    }

    @Test
    fun `implemented ColorOS features are ready`() {
        val definitions = FeatureCatalog().all().associateBy { it.feature }

        val clockSeconds = requireNotNull(definitions[EnhancementFeature.STATUS_BAR_SECONDS])
        val installerScan = requireNotNull(definitions[EnhancementFeature.SKIP_INSTALLER_SCAN])
        val removeInstallerDowngradeRestriction =
            requireNotNull(
                definitions[EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION],
            )
        val networkSpeedRefresh =
            requireNotNull(definitions[EnhancementFeature.NETWORK_SPEED_REFRESH_1S])
        val removeHearingSafetyReminder =
            requireNotNull(
                definitions[EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER],
            )
        val removeVpnWarning =
            requireNotNull(definitions[EnhancementFeature.REMOVE_VPN_NETWORK_WARNING])
        val disableThreeFingerAiMemory =
            requireNotNull(definitions[EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY])
        val allowAllAppsFloatingWindow =
            requireNotNull(definitions[EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW])
        val allowAllAppsSplitScreen =
            requireNotNull(definitions[EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN])
        val removeRecentSplitScreen =
            requireNotNull(definitions[EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN])
        val showRecentMemoryInfo =
            requireNotNull(definitions[EnhancementFeature.SHOW_RECENT_MEMORY_INFO])
        val corePatch = requireNotNull(definitions[EnhancementFeature.CORE_PATCH])
        val allowScreenCapture =
            requireNotNull(definitions[EnhancementFeature.ALLOW_SCREEN_CAPTURE])
        val xiaobuMaterial =
            requireNotNull(definitions[EnhancementFeature.XIAOBU_MATERIAL])
        assertEquals(FeatureAvailability.READY, clockSeconds.availability)
        assertEquals(FeatureAvailability.READY, installerScan.availability)
        assertEquals(
            FeatureAvailability.READY,
            removeInstallerDowngradeRestriction.availability,
        )
        assertEquals(FeatureAvailability.READY, networkSpeedRefresh.availability)
        assertEquals(FeatureAvailability.READY, removeHearingSafetyReminder.availability)
        assertEquals(FeatureAvailability.READY, removeVpnWarning.availability)
        assertEquals(FeatureAvailability.READY, disableThreeFingerAiMemory.availability)
        assertEquals(FeatureAvailability.READY, allowAllAppsFloatingWindow.availability)
        assertEquals(FeatureAvailability.READY, allowAllAppsSplitScreen.availability)
        assertEquals(FeatureAvailability.READY, removeRecentSplitScreen.availability)
        assertEquals(FeatureAvailability.READY, showRecentMemoryInfo.availability)
        assertEquals(FeatureAvailability.READY, corePatch.availability)
        assertEquals(FeatureAvailability.READY, allowScreenCapture.availability)
        assertEquals(FeatureAvailability.READY, xiaobuMaterial.availability)
        assertEquals(FeatureCategory.STATUS_BAR, clockSeconds.category)
        assertEquals(FeatureCategory.INSTALLER, installerScan.category)
        assertEquals(
            FeatureCategory.INSTALLER,
            removeInstallerDowngradeRestriction.category,
        )
        assertEquals(FeatureCategory.STATUS_BAR, networkSpeedRefresh.category)
        assertEquals(FeatureCategory.REMINDERS, removeHearingSafetyReminder.category)
        assertEquals(FeatureCategory.REMINDERS, removeVpnWarning.category)
        assertEquals(FeatureCategory.GESTURES, disableThreeFingerAiMemory.category)
        assertEquals(
            FeatureCategory.MULTITASKING,
            allowAllAppsFloatingWindow.category,
        )
        assertEquals(FeatureCategory.MULTITASKING, allowAllAppsSplitScreen.category)
        assertEquals(FeatureCategory.MULTITASKING, removeRecentSplitScreen.category)
        assertEquals(FeatureCategory.MULTITASKING, showRecentMemoryInfo.category)
        assertEquals(FeatureCategory.INSTALLER, corePatch.category)
        assertEquals(FeatureCategory.CAPTURE, allowScreenCapture.category)
        assertEquals(FeatureCategory.INPUT_METHOD, xiaobuMaterial.category)
    }

    @Test
    fun `feature toggles update settings and effective state`() {
        val useCase = DashboardUseCase(repository, PlatformInspector { platform })

        useCase.setFeatureEnabled(EnhancementFeature.STATUS_BAR_SECONDS, true)
        assertTrue(useCase.current().settings.statusBarSecondsEnabled)
        assertTrue(
            useCase.current().settings.isFeatureEnabled(EnhancementFeature.STATUS_BAR_SECONDS),
        )

        useCase.setFeatureEnabled(EnhancementFeature.SKIP_INSTALLER_SCAN, true)
        assertTrue(useCase.current().settings.skipInstallerScanEnabled)
        assertTrue(useCase.current().settings.statusBarSecondsEnabled)
    }

    @Test
    fun `core patch options update independently from capture switch`() {
        val useCase = DashboardUseCase(repository, PlatformInspector { platform })

        useCase.setCorePatchOption(CorePatchOption.ALLOW_DOWNGRADE, true)
        useCase.setCorePatchOption(CorePatchOption.BYPASS_MIN_SDK, true)
        useCase.setCorePatchOption(CorePatchOption.ALLOW_DOWNGRADE, false)
        useCase.setFeatureEnabled(EnhancementFeature.ALLOW_SCREEN_CAPTURE, true)

        val settings = useCase.current().settings
        assertFalse(settings.isCorePatchEnabled(CorePatchOption.ALLOW_DOWNGRADE))
        assertTrue(settings.isCorePatchEnabled(CorePatchOption.BYPASS_MIN_SDK))
        assertTrue(settings.allowScreenCaptureEnabled)
    }

    @Test
    fun `snapshot counts enabled ready features including core patch`() {
        val useCase = DashboardUseCase(repository, PlatformInspector { platform })

        assertEquals(
            FeatureCatalog().all().count { definition ->
                definition.availability == FeatureAvailability.READY
            },
            useCase.current().availableFeatureCount,
        )
        assertEquals(0, useCase.current().enabledFeatureCount)

        useCase.setFeatureEnabled(EnhancementFeature.STATUS_BAR_SECONDS, true)
        useCase.setCorePatchOption(CorePatchOption.ALLOW_DOWNGRADE, true)

        assertEquals(2, useCase.current().enabledFeatureCount)
    }

    @Test
    fun `xiaobu style settings normalize and remain independent`() {
        val useCase = DashboardUseCase(repository, PlatformInspector { platform })

        useCase.setFeatureEnabled(EnhancementFeature.XIAOBU_MATERIAL, true)
        useCase.setXiaobuSmartCornersEnabled(false)
        useCase.setXiaobuCustomStyleEnabled(false)
        useCase.setXiaobuStyleOpacityPercent(140)
        useCase.setXiaobuStyleBlurRadiusPx(240)

        val settings = useCase.current().settings
        assertTrue(settings.xiaobuMaterialEnabled)
        assertFalse(settings.xiaobuSmartCornersEnabled)
        assertFalse(settings.xiaobuCustomStyleEnabled)
        assertEquals(-1, settings.xiaobuStyleOpacityPercent)
        assertEquals(240, settings.xiaobuStyleBlurRadiusPx)
        assertFalse(settings.allowScreenCaptureEnabled)
    }

    @Test
    fun `appearance settings update without changing feature switches`() {
        val useCase = DashboardUseCase(repository, PlatformInspector { platform })

        useCase.setUiScalePercent(115)
        useCase.setFontSizePercent(120)
        useCase.setThemeMode(ThemeMode.DARK)
        useCase.setAccentColor(AccentColor.PURPLE)
        useCase.setLanguage(AppLanguageMode.ZH_CN)

        val settings = useCase.current().settings
        assertEquals(115, settings.uiScalePercent)
        assertEquals(120, settings.fontSizePercent)
        assertEquals(ThemeMode.DARK, settings.themeMode)
        assertEquals(AccentColor.PURPLE, settings.accentColor)
        assertEquals(AppLanguageMode.ZH_CN, settings.language)
        assertFalse(settings.statusBarSecondsEnabled)
    }

    @Test
    fun `reset restores appearance defaults`() {
        val useCase = DashboardUseCase(repository, PlatformInspector { platform })
        useCase.setThemeMode(ThemeMode.DARK)
        useCase.setAccentColor(AccentColor.PINK)
        useCase.setLanguage(AppLanguageMode.ZH_CN)

        useCase.reset()

        assertEquals(EnhancementSettings(), useCase.current().settings)
    }
}

private class FakeSettingsRepository : SettingsRepository {
    private val state = MutableStateFlow(EnhancementSettings())
    override val settings: StateFlow<EnhancementSettings> = state

    override fun setFeatureEnabled(feature: EnhancementFeature, enabled: Boolean) {
        state.value =
            when (feature) {
                EnhancementFeature.STATUS_BAR_SECONDS ->
                    state.value.copy(statusBarSecondsEnabled = enabled)

                EnhancementFeature.SKIP_INSTALLER_SCAN ->
                    state.value.copy(skipInstallerScanEnabled = enabled)

                EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION ->
                    state.value.copy(
                        removeInstallerDowngradeRestrictionEnabled = enabled,
                    )

                EnhancementFeature.NETWORK_SPEED_REFRESH_1S ->
                    state.value.copy(networkSpeedRefresh1sEnabled = enabled)

                EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER ->
                    state.value.copy(removeHearingSafetyReminderEnabled = enabled)

                EnhancementFeature.REMOVE_VPN_NETWORK_WARNING ->
                    state.value.copy(removeVpnNetworkWarningEnabled = enabled)

                EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY ->
                    state.value.copy(disableThreeFingerAiMemoryEnabled = enabled)

                EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW ->
                    state.value.copy(allowAllAppsFloatingWindowEnabled = enabled)

                EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN ->
                    state.value.copy(allowAllAppsSplitScreenEnabled = enabled)

                EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN ->
                    state.value.copy(removeRecentSplitScreenEnabled = enabled)

                EnhancementFeature.SHOW_RECENT_MEMORY_INFO ->
                    state.value.copy(showRecentMemoryInfoEnabled = enabled)

                EnhancementFeature.ALLOW_SCREEN_CAPTURE ->
                    state.value.copy(allowScreenCaptureEnabled = enabled)

                EnhancementFeature.XIAOBU_MATERIAL ->
                    state.value.copy(xiaobuMaterialEnabled = enabled)

                else -> state.value
            }
    }

    override fun setCorePatchOption(option: CorePatchOption, enabled: Boolean) {
        state.value =
            state.value.copy(
                corePatchOptions =
                    state.value.corePatchOptions.toMutableSet().apply {
                        if (enabled) {
                            add(option)
                        } else {
                            remove(option)
                        }
                    }.toSet(),
            )
    }

    override fun setXiaobuSmartCornersEnabled(enabled: Boolean) {
        state.value = state.value.copy(xiaobuSmartCornersEnabled = enabled)
    }

    override fun setXiaobuCustomStyleEnabled(enabled: Boolean) {
        state.value = state.value.copy(xiaobuCustomStyleEnabled = enabled)
    }

    override fun setXiaobuStyleOpacityPercent(percent: Int) {
        state.value =
            state.value.copy(
                xiaobuStyleOpacityPercent =
                    normalizeXiaobuStyleOpacityPercent(percent),
            )
    }

    override fun setXiaobuStyleBlurRadiusPx(radiusPx: Int) {
        state.value =
            state.value.copy(
                xiaobuStyleBlurRadiusPx =
                    normalizeXiaobuStyleBlurRadiusPx(radiusPx),
            )
    }

    override fun setUiScalePercent(percent: Int) {
        state.value =
            state.value.copy(uiScalePercent = normalizeUiScalePercent(percent))
    }

    override fun setFontSizePercent(percent: Int) {
        state.value =
            state.value.copy(fontSizePercent = normalizeFontSizePercent(percent))
    }

    override fun setThemeMode(mode: ThemeMode) {
        state.value = state.value.copy(themeMode = mode)
    }

    override fun setAccentColor(color: AccentColor) {
        state.value = state.value.copy(accentColor = color)
    }

    override fun setLanguage(language: AppLanguageMode) {
        state.value = state.value.copy(language = language)
    }

    override fun reset() {
        state.value = EnhancementSettings()
    }
}

private fun PlatformInspector(block: () -> PlatformInfo): PlatformInspector =
    object : PlatformInspector {
        override fun inspect(): PlatformInfo = block()
    }
