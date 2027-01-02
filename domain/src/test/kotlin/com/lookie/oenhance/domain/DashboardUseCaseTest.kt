package com.lookie.oenhance.domain

import com.lookie.oenhance.contract.AccentColor
import com.lookie.oenhance.contract.AppLanguageMode
import com.lookie.oenhance.contract.AppSelection
import com.lookie.oenhance.contract.AppSelectionKey
import com.lookie.oenhance.contract.AppSelectionMode
import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.DataActivityIndicatorTarget
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.FeatureAvailability
import com.lookie.oenhance.contract.FeatureCategory
import com.lookie.oenhance.contract.HideCarrierSurface
import com.lookie.oenhance.contract.HideDesktopTextTarget
import com.lookie.oenhance.contract.HideNotificationTarget
import com.lookie.oenhance.contract.LsposedScope
import com.lookie.oenhance.contract.ModuleRuntimeInfo
import com.lookie.oenhance.contract.RemoveCountdownTarget
import com.lookie.oenhance.contract.PlatformInfo
import com.lookie.oenhance.contract.ThemeMode
import com.lookie.oenhance.contract.XiaobuFontWeightMode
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
    private val allScopes =
        ModuleScopeSource {
            ModuleScopeSnapshot(
                available = true,
                selectedScopes = LsposedScope.entries.toSet(),
            )
        }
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
                EnhancementFeature.STATUS_BAR_ICON_SORT,
                EnhancementFeature.HIDE_STATUS_BAR_CARRIER,
                EnhancementFeature.HIDE_DATA_ACTIVITY_INDICATOR,
                EnhancementFeature.HIDE_DESKTOP_TEXT,
                EnhancementFeature.HIDE_DESKTOP_APPS,
                EnhancementFeature.HIDE_SELECTED_NOTIFICATIONS,
                EnhancementFeature.NOTIFICATION_CENTER_DATE_FORMAT,
                EnhancementFeature.REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT,
                EnhancementFeature.HIDE_DEVELOPER_MODE,
                EnhancementFeature.HIDE_BATTERY_CHARGING_ICON,
                EnhancementFeature.SKIP_INSTALLER_SCAN,
                EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION,
                EnhancementFeature.NETWORK_SPEED_REFRESH_1S,
                EnhancementFeature.FLUID_CLOUD_AUTO_HIDE,
                EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER,
                EnhancementFeature.REMOVE_COUNTDOWN,
                EnhancementFeature.FILE_PICKER_DEFAULT_FILES,
                EnhancementFeature.REMOVE_VPN_NETWORK_WARNING,
                EnhancementFeature.VPN_TETHERING,
                EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY,
                EnhancementFeature.REMOVE_APP_CLONE_LIMIT,
                EnhancementFeature.ALLOW_ALL_APPS_CLONE,
                EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW,
                EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN,
                EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN,
                EnhancementFeature.SHOW_RECENT_MEMORY_INFO,
                EnhancementFeature.RECENT_APP_ICON_DETAILS,
                EnhancementFeature.CORE_PATCH,
                EnhancementFeature.ALLOW_SCREEN_CAPTURE,
                EnhancementFeature.FORCE_DARK_ALL_APPS,
                EnhancementFeature.XIAOBU_MATERIAL,
                EnhancementFeature.XIAOBU_FONT_WEIGHT,
                EnhancementFeature.DARK_SPLASH,
                EnhancementFeature.DISABLE_APP_BRIGHTNESS,
                EnhancementFeature.ICON_STYLE,
            ),
            features.toSet(),
        )
    }

    @Test
    fun `dashboard snapshot includes module runtime diagnostics`() {
        var runtime =
            ModuleRuntimeInfo(
                available = true,
                frameworkName = "LSPosed",
                frameworkApiVersion = 102,
                frameworkVersion = "1.10.1",
                runtimeName = "LIBXPOSED",
                moduleActive = true,
                channelVersionMismatchPackages = setOf("com.android.systemui"),
            )
        val useCase =
            DashboardUseCase(
                settingsRepository = repository,
                platformInspector = PlatformInspector { platform },
                moduleScopeSource = allScopes,
                moduleRuntimeSource = ModuleRuntimeSource { runtime },
            )

        assertEquals(ModuleRuntimeInfo(), useCase.current().moduleRuntime)
        useCase.refreshModuleRuntime()
        assertEquals(runtime, useCase.current().moduleRuntime)

        runtime =
            runtime.copy(
                frameworkName = "LSPosed Next",
                moduleActive = false,
            )
        useCase.refreshModuleRuntime()

        assertEquals(runtime, useCase.current().moduleRuntime)
    }

    @Test
    fun `platform inspection and visible icon slots are deferred and decoupled`() {
        var inspectCount = 0
        val visibleSlots = MutableStateFlow<Set<String>>(emptySet())
        val useCase =
            DashboardUseCase(
                settingsRepository = repository,
                platformInspector =
                    PlatformInspector {
                        inspectCount += 1
                        platform
                    },
                moduleScopeSource = allScopes,
                statusBarVisibleIconsSource =
                    object : StatusBarVisibleIconsSource {
                        override val slots: StateFlow<Set<String>> = visibleSlots
                    },
            )

        assertEquals(0, inspectCount)
        assertEquals(PlatformInfo(), useCase.current().platform)

        visibleSlots.value = setOf("wifi")
        assertEquals(PlatformInfo(), useCase.current().platform)
        assertEquals(setOf("wifi"), useCase.statusBarVisibleIconSlots.value)

        useCase.refreshPlatform()
        assertEquals(1, inspectCount)
        assertEquals(platform, useCase.current().platform)
    }

    @Test
    fun `implemented ColorOS features are ready`() {
        val definitions = FeatureCatalog().all().associateBy { it.feature }

        val clockSeconds = requireNotNull(definitions[EnhancementFeature.STATUS_BAR_SECONDS])
        val statusBarIconSort =
            requireNotNull(definitions[EnhancementFeature.STATUS_BAR_ICON_SORT])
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
        val filePickerDefaultFiles =
            requireNotNull(definitions[EnhancementFeature.FILE_PICKER_DEFAULT_FILES])
        val removeVpnWarning =
            requireNotNull(definitions[EnhancementFeature.REMOVE_VPN_NETWORK_WARNING])
        val vpnTethering =
            requireNotNull(definitions[EnhancementFeature.VPN_TETHERING])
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
        val recentAppIconDetails =
            requireNotNull(definitions[EnhancementFeature.RECENT_APP_ICON_DETAILS])
        val hideDesktopText =
            requireNotNull(definitions[EnhancementFeature.HIDE_DESKTOP_TEXT])
        val hideDesktopApps =
            requireNotNull(definitions[EnhancementFeature.HIDE_DESKTOP_APPS])
        assertEquals(FeatureAvailability.READY, hideDesktopText.availability)
        assertEquals(FeatureAvailability.READY, hideDesktopApps.availability)
        assertEquals(FeatureCategory.LAUNCHER_AND_DISPLAY, hideDesktopText.category)
        assertEquals(FeatureCategory.LAUNCHER_AND_DISPLAY, hideDesktopApps.category)
        val corePatch = requireNotNull(definitions[EnhancementFeature.CORE_PATCH])
        val allowScreenCapture =
            requireNotNull(definitions[EnhancementFeature.ALLOW_SCREEN_CAPTURE])
        val forceDarkAllApps =
            requireNotNull(definitions[EnhancementFeature.FORCE_DARK_ALL_APPS])
        val xiaobuMaterial =
            requireNotNull(definitions[EnhancementFeature.XIAOBU_MATERIAL])
        assertEquals(FeatureAvailability.READY, clockSeconds.availability)
        assertEquals(FeatureAvailability.READY, statusBarIconSort.availability)
        assertEquals(FeatureAvailability.READY, installerScan.availability)
        assertEquals(
            FeatureAvailability.READY,
            removeInstallerDowngradeRestriction.availability,
        )
        assertEquals(FeatureAvailability.READY, networkSpeedRefresh.availability)
        assertEquals(FeatureAvailability.READY, removeHearingSafetyReminder.availability)
        assertEquals(FeatureAvailability.READY, filePickerDefaultFiles.availability)
        assertEquals(FeatureAvailability.READY, removeVpnWarning.availability)
        assertEquals(FeatureAvailability.READY, vpnTethering.availability)
        assertEquals(FeatureAvailability.READY, disableThreeFingerAiMemory.availability)
        assertEquals(FeatureAvailability.READY, allowAllAppsFloatingWindow.availability)
        assertEquals(FeatureAvailability.READY, allowAllAppsSplitScreen.availability)
        assertEquals(FeatureAvailability.READY, removeRecentSplitScreen.availability)
        assertEquals(FeatureAvailability.READY, showRecentMemoryInfo.availability)
        assertEquals(FeatureAvailability.READY, recentAppIconDetails.availability)
        assertEquals(FeatureAvailability.READY, corePatch.availability)
        assertEquals(FeatureAvailability.READY, allowScreenCapture.availability)
        assertEquals(FeatureAvailability.READY, forceDarkAllApps.availability)
        assertEquals(FeatureAvailability.READY, xiaobuMaterial.availability)
        assertEquals(
            FeatureCategory.STATUS_BAR_AND_NOTIFICATIONS,
            clockSeconds.category,
        )
        assertEquals(
            FeatureCategory.STATUS_BAR_AND_NOTIFICATIONS,
            statusBarIconSort.category,
        )
        assertEquals(
            FeatureCategory.INSTALLER_AND_SECURITY,
            installerScan.category,
        )
        assertEquals(
            FeatureCategory.INSTALLER_AND_SECURITY,
            removeInstallerDowngradeRestriction.category,
        )
        assertEquals(
            FeatureCategory.STATUS_BAR_AND_NOTIFICATIONS,
            networkSpeedRefresh.category,
        )
        assertEquals(
            FeatureCategory.SYSTEM_BEHAVIOR,
            removeHearingSafetyReminder.category,
        )
        assertEquals(FeatureCategory.SYSTEM_BEHAVIOR, filePickerDefaultFiles.category)
        assertEquals(FeatureCategory.SYSTEM_BEHAVIOR, removeVpnWarning.category)
        assertEquals(
            FeatureCategory.SYSTEM_BEHAVIOR,
            disableThreeFingerAiMemory.category,
        )
        assertEquals(
            FeatureCategory.MULTITASKING,
            allowAllAppsFloatingWindow.category,
        )
        assertEquals(FeatureCategory.MULTITASKING, allowAllAppsSplitScreen.category)
        assertEquals(FeatureCategory.MULTITASKING, removeRecentSplitScreen.category)
        assertEquals(FeatureCategory.MULTITASKING, showRecentMemoryInfo.category)
        assertEquals(FeatureCategory.MULTITASKING, recentAppIconDetails.category)
        assertEquals(
            FeatureCategory.INSTALLER_AND_SECURITY,
            corePatch.category,
        )
        assertEquals(
            FeatureCategory.INSTALLER_AND_SECURITY,
            allowScreenCapture.category,
        )
        assertEquals(
            FeatureCategory.LAUNCHER_AND_DISPLAY,
            forceDarkAllApps.category,
        )
        assertEquals(FeatureCategory.SYSTEM_BEHAVIOR, xiaobuMaterial.category)
    }

    @Test
    fun `hide carrier surfaces are applied in one settings mutation`() {
        val useCase =
            DashboardUseCase(
                repository,
                PlatformInspector { platform },
                allScopes,
            )

        useCase.setHideCarrierSurfaces(
            setOf(
                HideCarrierSurface.NOTIFICATION_CENTER,
                HideCarrierSurface.LOCKSCREEN,
            ),
        )

        assertTrue(
            useCase.current().settings
                .isHideCarrierSurfaceEnabled(HideCarrierSurface.NOTIFICATION_CENTER),
        )
        assertFalse(
            useCase.current().settings
                .isHideCarrierSurfaceEnabled(HideCarrierSurface.CONTROL_CENTER),
        )
        assertTrue(
            useCase.current().settings
                .isHideCarrierSurfaceEnabled(HideCarrierSurface.LOCKSCREEN),
        )
    }

    @Test
    fun `hide desktop text targets are applied in one settings mutation`() {
        val useCase =
            DashboardUseCase(
                repository,
                PlatformInspector { platform },
                allScopes,
            )

        useCase.setHideDesktopTextTargets(
            setOf(
                HideDesktopTextTarget.APP,
                HideDesktopTextTarget.WIDGET,
            ),
        )

        assertTrue(
            useCase.current().settings
                .isHideDesktopTextTargetEnabled(HideDesktopTextTarget.APP),
        )
        assertFalse(
            useCase.current().settings
                .isHideDesktopTextTargetEnabled(HideDesktopTextTarget.FOLDER),
        )
        assertTrue(
            useCase.current().settings
                .isHideDesktopTextTargetEnabled(HideDesktopTextTarget.WIDGET),
        )
    }

    @Test
    fun `hide notification targets are applied in one settings mutation`() {
        val useCase =
            DashboardUseCase(
                repository,
                PlatformInspector { platform },
                allScopes,
            )

        useCase.setHideNotificationTargets(
            setOf(
                HideNotificationTarget.DND_ENABLED,
                HideNotificationTarget.DEVELOPER_OPTIONS_ENABLED,
            ),
        )

        assertTrue(
            useCase.current().settings
                .isFeatureEnabled(EnhancementFeature.HIDE_SELECTED_NOTIFICATIONS),
        )
        assertTrue(
            useCase.current().settings
                .isHideNotificationTargetEnabled(HideNotificationTarget.DND_ENABLED),
        )
        assertTrue(
            useCase.current().settings
                .isHideNotificationTargetEnabled(
                    HideNotificationTarget.DEVELOPER_OPTIONS_ENABLED,
                ),
        )
    }

    @Test
    fun `remove countdown targets are applied in one settings mutation`() {
        val useCase =
            DashboardUseCase(
                repository,
                PlatformInspector { platform },
                allScopes,
            )

        useCase.setRemoveCountdownTargets(
            setOf(
                RemoveCountdownTarget.GALLERY_RECYCLE_DELETE,
                RemoveCountdownTarget.PHONE_MANAGER_ALLOWLIST,
            ),
        )

        assertTrue(
            useCase.current().settings
                .isRemoveCountdownTargetEnabled(
                    RemoveCountdownTarget.GALLERY_RECYCLE_DELETE,
                ),
        )
        assertTrue(
            useCase.current().settings
                .isRemoveCountdownTargetEnabled(
                    RemoveCountdownTarget.PHONE_MANAGER_ALLOWLIST,
                ),
        )
        assertTrue(useCase.current().settings.removeCountdownEnabled)
    }

    @Test
    fun `feature toggles update settings and effective state`() {
        val useCase = DashboardUseCase(repository, PlatformInspector { platform }, allScopes)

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
    fun `missing scopes block enabling without changing settings`() {
        val useCase =
            DashboardUseCase(
                repository,
                PlatformInspector { platform },
                ModuleScopeSource {
                    ModuleScopeSnapshot(
                        available = true,
                        selectedScopes = setOf(LsposedScope.SYSTEM_UI),
                    )
                },
            )

        val result =
            useCase.setFeatureEnabled(
                EnhancementFeature.STATUS_BAR_SECONDS,
                true,
            )

        assertEquals(
            FeatureMutationResult.MissingScopes(setOf(LsposedScope.SETTINGS)),
            result,
        )
        assertFalse(useCase.current().settings.statusBarSecondsEnabled)
    }

    @Test
    fun `unavailable scope query blocks enabling but never blocks disabling`() {
        val useCase =
            DashboardUseCase(
                repository,
                PlatformInspector { platform },
                ModuleScopeSource { ModuleScopeSnapshot.unavailable },
            )
        assertEquals(
            FeatureMutationResult.ScopeQueryUnavailable,
            useCase.setFeatureEnabled(
                EnhancementFeature.STATUS_BAR_SECONDS,
                true,
            ),
        )
        assertFalse(useCase.current().settings.statusBarSecondsEnabled)

        val allowedUseCase =
            DashboardUseCase(
                repository,
                PlatformInspector { platform },
                allScopes,
            )
        assertEquals(
            FeatureMutationResult.Applied,
            allowedUseCase.setFeatureEnabled(
                EnhancementFeature.STATUS_BAR_SECONDS,
                true,
            ),
        )
        assertEquals(
            FeatureMutationResult.Applied,
            useCase.setFeatureEnabled(
                EnhancementFeature.STATUS_BAR_SECONDS,
                false,
            ),
        )
        assertFalse(useCase.current().settings.statusBarSecondsEnabled)
    }

    @Test
    fun `scope refresh returns and publishes the latest selected packages`() {
        var selectedScopes = setOf(LsposedScope.SYSTEM_UI)
        val scopeSource =
            ModuleScopeSource {
                ModuleScopeSnapshot(
                    available = true,
                    selectedScopes = selectedScopes,
                )
            }
        val useCase =
            DashboardUseCase(
                repository,
                PlatformInspector { platform },
                scopeSource,
            )

        assertEquals(
            setOf("com.android.systemui"),
            useCase.refreshModuleScope().selectedPackages,
        )

        selectedScopes = setOf(LsposedScope.SETTINGS, LsposedScope.SYSTEM_UI)
        val refreshed = useCase.refreshModuleScope()

        assertEquals(
            setOf("com.android.settings", "com.android.systemui"),
            refreshed.selectedPackages,
        )
        assertEquals(refreshed.selectedPackages, useCase.current().scopePackages)
    }

    @Test
    fun `core patch options use the core patch feature scopes`() {
        val useCase =
            DashboardUseCase(
                repository,
                PlatformInspector { platform },
                ModuleScopeSource {
                    ModuleScopeSnapshot(
                        available = true,
                        selectedScopes = setOf(LsposedScope.SETTINGS),
                    )
                },
            )

        assertEquals(
            FeatureMutationResult.MissingScopes(setOf(LsposedScope.SYSTEM_FRAMEWORK)),
            useCase.setCorePatchOption(CorePatchOption.ALLOW_DOWNGRADE, true),
        )
        assertFalse(
            useCase.current().settings.isCorePatchEnabled(CorePatchOption.ALLOW_DOWNGRADE),
        )
    }

    @Test
    fun `core patch options update independently from capture switch`() {
        val useCase = DashboardUseCase(repository, PlatformInspector { platform }, allScopes)

        useCase.setCorePatchOption(CorePatchOption.ALLOW_DOWNGRADE, true)
        useCase.setCorePatchOption(CorePatchOption.BYPASS_MIN_SDK, true)
        useCase.setCorePatchOption(CorePatchOption.ALLOW_DOWNGRADE, false)
        useCase.setFeatureEnabled(EnhancementFeature.ALLOW_SCREEN_CAPTURE, true)

        val settings = useCase.current().settings
        assertFalse(settings.isCorePatchEnabled(CorePatchOption.ALLOW_DOWNGRADE))
        assertTrue(settings.isCorePatchEnabled(CorePatchOption.BYPASS_MIN_SDK))
        assertTrue(settings.allowScreenCaptureEnabled)
        assertTrue(settings.corePatchEnabled)

        useCase.setFeatureEnabled(EnhancementFeature.CORE_PATCH, false)
        assertFalse(useCase.current().settings.corePatchEnabled)
        assertFalse(
            useCase.current().settings.isCorePatchEnabled(
                CorePatchOption.BYPASS_MIN_SDK,
            ),
        )
        assertTrue(
            useCase.current().settings.isCorePatchOptionSelected(
                CorePatchOption.BYPASS_MIN_SDK,
            ),
        )
    }

    @Test
    fun `snapshot counts enabled ready features including core patch`() {
        val useCase = DashboardUseCase(repository, PlatformInspector { platform }, allScopes)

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

        useCase.setFeatureEnabled(EnhancementFeature.CORE_PATCH, false)
        assertEquals(1, useCase.current().enabledFeatureCount)
    }

    @Test
    fun `xiaobu style settings normalize and remain independent`() {
        val useCase = DashboardUseCase(repository, PlatformInspector { platform }, allScopes)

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
    fun `xiaobu font weight toggle and value persist independently`() {
        val useCase = DashboardUseCase(repository, PlatformInspector { platform }, allScopes)

        assertEquals(
            FeatureMutationResult.Applied,
            useCase.setXiaobuFontWeightMode(
                XiaobuFontWeightMode.KEYBOARD_ONLY,
            ),
        )
        useCase.setXiaobuFontWeight(460)

        val settings = useCase.current().settings
        assertFalse(settings.xiaobuMaterialEnabled)
        assertTrue(settings.xiaobuFontWeightEnabled)
        assertEquals(
            XiaobuFontWeightMode.KEYBOARD_ONLY,
            settings.xiaobuFontWeightMode,
        )
        assertEquals(500, settings.xiaobuFontWeight)

        useCase.setFeatureEnabled(EnhancementFeature.XIAOBU_MATERIAL, true)
        useCase.setXiaobuFontWeightMode(XiaobuFontWeightMode.OFF)
        assertFalse(useCase.current().settings.xiaobuFontWeightEnabled)
        assertTrue(useCase.current().settings.xiaobuMaterialEnabled)
    }

    @Test
    fun `appearance settings update without changing feature switches`() {
        val useCase = DashboardUseCase(repository, PlatformInspector { platform }, allScopes)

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
        val useCase = DashboardUseCase(repository, PlatformInspector { platform }, allScopes)
        useCase.setThemeMode(ThemeMode.DARK)
        useCase.setAccentColor(AccentColor.PINK)
        useCase.setLanguage(AppLanguageMode.ZH_CN)

        useCase.reset()

        assertEquals(EnhancementSettings(), useCase.current().settings)
    }

    @Test
    fun `importSettings replaces the whole settings snapshot`() {
        val useCase = DashboardUseCase(repository, PlatformInspector { platform }, allScopes)
        useCase.setThemeMode(ThemeMode.DARK)
        val imported =
            EnhancementSettings(
                statusBarSecondsEnabled = true,
                uiScalePercent = 115,
                accentColor = AccentColor.PINK,
            )

        useCase.importSettings(imported)

        assertEquals(imported.normalized(), useCase.current().settings)
    }
}

private class FakeSettingsRepository : SettingsRepository {
    private val state = MutableStateFlow(EnhancementSettings())
    override val settings: StateFlow<EnhancementSettings> = state

    override fun setFeatureEnabled(feature: EnhancementFeature, enabled: Boolean) {
        state.value =
            when (feature) {
                EnhancementFeature.HIDE_STATUS_BAR_CARRIER ->
                    state.value.copy(hideStatusBarCarrierEnabled = enabled)

                EnhancementFeature.HIDE_DATA_ACTIVITY_INDICATOR ->
                    state.value.copy(hideDataActivityIndicatorEnabled = enabled)

                EnhancementFeature.HIDE_DESKTOP_TEXT ->
                    state.value.copy(hideDesktopTextEnabled = enabled)

                EnhancementFeature.HIDE_DESKTOP_APPS ->
                    state.value.copy(hideDesktopAppsEnabled = enabled)

                EnhancementFeature.HIDE_BATTERY_CHARGING_ICON ->
                    state.value.copy(hideBatteryChargingIconEnabled = enabled)

                EnhancementFeature.STATUS_BAR_SECONDS ->
                    state.value.copy(statusBarSecondsEnabled = enabled)

                EnhancementFeature.STATUS_BAR_ICON_SORT ->
                    state.value.copy(statusBarIconSortEnabled = enabled)

                EnhancementFeature.SKIP_INSTALLER_SCAN ->
                    state.value.copy(skipInstallerScanEnabled = enabled)

                EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION ->
                    state.value.copy(
                        removeInstallerDowngradeRestrictionEnabled = enabled,
                    )

                EnhancementFeature.NETWORK_SPEED_REFRESH_1S ->
                    state.value.copy(networkSpeedRefresh1sEnabled = enabled)

                EnhancementFeature.FLUID_CLOUD_AUTO_HIDE ->
                    state.value.copy(fluidCloudAutoHideEnabled = enabled)

                EnhancementFeature.HIDE_SELECTED_NOTIFICATIONS ->
                    state.value.copy(hideSelectedNotificationsEnabled = enabled)

                EnhancementFeature.NOTIFICATION_CENTER_DATE_FORMAT ->
                    state.value.copy(notificationCenterDateFormatEnabled = enabled)

                EnhancementFeature.REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT ->
                    state.value.copy(
                        removeScreenRecognitionPrivacyLimitEnabled = enabled,
                    )

                EnhancementFeature.HIDE_DEVELOPER_MODE ->
                    state.value.copy(hideDeveloperModeEnabled = enabled)

                EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER ->
                    state.value.copy(removeHearingSafetyReminderEnabled = enabled)

                EnhancementFeature.FILE_PICKER_DEFAULT_FILES ->
                    state.value.copy(filePickerDefaultFilesEnabled = enabled)

                EnhancementFeature.REMOVE_VPN_NETWORK_WARNING ->
                    state.value.copy(removeVpnNetworkWarningEnabled = enabled)

                EnhancementFeature.VPN_TETHERING ->
                    state.value.copy(vpnTetheringEnabled = enabled)

                EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY ->
                    state.value.copy(disableThreeFingerAiMemoryEnabled = enabled)

                EnhancementFeature.REMOVE_APP_CLONE_LIMIT ->
                    state.value.copy(removeAppCloneLimitEnabled = enabled)

                EnhancementFeature.ALLOW_ALL_APPS_CLONE ->
                    state.value.copy(allowAllAppsCloneEnabled = enabled)

                EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW ->
                    state.value.copy(allowAllAppsFloatingWindowEnabled = enabled)

                EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN ->
                    state.value.copy(allowAllAppsSplitScreenEnabled = enabled)

                EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN ->
                    state.value.copy(removeRecentSplitScreenEnabled = enabled)

                EnhancementFeature.SHOW_RECENT_MEMORY_INFO ->
                    state.value.copy(showRecentMemoryInfoEnabled = enabled)

                EnhancementFeature.RECENT_APP_ICON_DETAILS ->
                    state.value.copy(recentAppIconDetailsEnabled = enabled)

                EnhancementFeature.ALLOW_SCREEN_CAPTURE ->
                    state.value.copy(allowScreenCaptureEnabled = enabled)

                EnhancementFeature.FORCE_DARK_ALL_APPS ->
                    state.value.copy(forceDarkAllAppsEnabled = enabled)

                EnhancementFeature.XIAOBU_MATERIAL ->
                    state.value.copy(xiaobuMaterialEnabled = enabled)

                EnhancementFeature.CORE_PATCH ->
                    state.value.copy(corePatchEnabled = enabled)

                else -> state.value
            }
    }

    override fun setHideCarrierSurfaces(hidden: Set<HideCarrierSurface>) {
        state.value = state.value.withHideCarrierSurfaces(hidden)
    }

    override fun setHideDataActivityIndicatorTargets(
        targets: Set<DataActivityIndicatorTarget>,
    ) {
        state.value = state.value.withHideDataActivityIndicatorTargets(targets)
    }

    override fun setHideDesktopTextTargets(hidden: Set<HideDesktopTextTarget>) {
        state.value = state.value.withHideDesktopTextTargets(hidden)
    }

    override fun setHideNotificationTargets(targets: Set<HideNotificationTarget>) {
        state.value = state.value.withHideNotificationTargets(targets)
    }

    override fun setRemoveCountdownTargets(targets: Set<RemoveCountdownTarget>) {
        state.value = state.value.withRemoveCountdownTargets(targets)
    }

    override fun setCorePatchOption(option: CorePatchOption, enabled: Boolean) {
        state.value =
            state.value.withCorePatchOption(option, enabled)
    }

    override fun setStatusBarIconOrder(
        order: List<String>,
        movedSlots: Set<String>,
    ) {
        state.value =
            state.value.copy(
                statusBarIconOrder = order,
                statusBarIconMovedSlots = movedSlots,
            )
    }

    override fun setStatusBarIconOnlyVisibleEnabled(enabled: Boolean) {
        state.value =
            state.value.copy(statusBarIconOnlyVisibleEnabled = enabled)
    }

    override fun setStatusBarIconHidden(
        slot: String,
        hidden: Boolean,
    ) {
        val hiddenSlots = state.value.statusBarIconHiddenSlots.toMutableSet()
        if (hidden) {
            hiddenSlots.add(slot)
        } else {
            hiddenSlots.remove(slot)
        }
        state.value =
            state.value.copy(statusBarIconHiddenSlots = hiddenSlots)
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

    override fun setXiaobuFontWeightMode(mode: XiaobuFontWeightMode) {
        state.value = state.value.withXiaobuFontWeightMode(mode)
    }

    override fun setXiaobuFontWeight(weight: Int) {
        state.value =
            state.value.copy(
                xiaobuFontWeight =
                    com.lookie.oenhance.contract.normalizeXiaobuFontWeight(
                        weight,
                    ),
            )
    }

    override fun setNetworkSpeedRefreshIntervalMs(intervalMs: Int) {
        state.value =
            state.value.copy(
                networkSpeedRefreshIntervalMs =
                    com.lookie.oenhance.contract
                        .normalizeNetworkSpeedRefreshIntervalMs(intervalMs),
            )
    }

    override fun setFluidCloudAutoHideSeconds(seconds: Int) {
        state.value =
            state.value.copy(
                fluidCloudAutoHideSeconds =
                    com.lookie.oenhance.contract.normalizeFluidCloudAutoHideSeconds(seconds),
            )
    }

    override fun setNotificationCenterDateFormat(pattern: String) {
        state.value =
            state.value.copy(
                notificationCenterDateFormat =
                    com.lookie.oenhance.contract
                        .normalizeNotificationCenterDateFormat(pattern),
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

    override fun setHideModuleFromRecentsEnabled(enabled: Boolean) {
        state.value = state.value.copy(hideModuleFromRecentsEnabled = enabled)
    }

    override fun setHideModuleLauncherIconEnabled(enabled: Boolean) {
        state.value = state.value.copy(hideModuleLauncherIconEnabled = enabled)
    }

    override fun setUseFloatingBottomBarEnabled(enabled: Boolean) {
        state.value = state.value.copy(useFloatingBottomBarEnabled = enabled)
    }

    override fun setVerboseLogEnabled(enabled: Boolean) {
        state.value = state.value.copy(verboseLogEnabled = enabled)
    }

    override fun setAppSelections(
        key: AppSelectionKey,
        selections: Set<AppSelection>,
    ) {
        state.value = state.value.withAppSelections(key, selections)
    }

    override fun setAppSelectionMode(
        key: AppSelectionKey,
        mode: AppSelectionMode,
    ) {
        state.value = state.value.withSelectionMode(key, mode)
    }

    override fun replaceAll(settings: EnhancementSettings) {
        state.value = settings.normalized()
    }

    override fun reset() {
        state.value = EnhancementSettings()
    }
}

private fun PlatformInspector(block: () -> PlatformInfo): PlatformInspector =
    object : PlatformInspector {
        override fun inspect(): PlatformInfo = block()
    }
