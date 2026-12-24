package com.lookie.oenhance.inject

import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.LAUNCHER_PACKAGE
import com.lookie.oenhance.contract.NETWORK_SERVICE_PACKAGE
import com.lookie.oenhance.contract.PACKAGE_INSTALLER_PACKAGE
import com.lookie.oenhance.contract.SETTINGS_PACKAGE
import com.lookie.oenhance.contract.SUBSYSTEM_PACKAGE
import com.lookie.oenhance.contract.SYSTEM_UI_PACKAGE
import com.lookie.oenhance.contract.XIAOBU_KEYBOARD_PACKAGE
import com.lookie.oenhance.inject.feature.capture.CaptureProfiles
import com.lookie.oenhance.inject.feature.capture.ScreenCaptureClientHook
import com.lookie.oenhance.inject.feature.capture.ScreenCaptureSystemServerHook
import com.lookie.oenhance.inject.feature.corepatch.CorePatchProfiles
import com.lookie.oenhance.inject.feature.corepatch.CorePatchSharedUserHook
import com.lookie.oenhance.inject.feature.corepatch.CorePatchSystemServerHook
import com.lookie.oenhance.inject.feature.installer.InstallerDowngradeHook
import com.lookie.oenhance.inject.feature.installer.InstallerScanHook
import com.lookie.oenhance.inject.feature.xiaobu.XiaobuHostProfiles
import com.lookie.oenhance.inject.feature.xiaobu.XiaobuMaterialHook
import com.lookie.oenhance.inject.host.HookAdapterSpec
import com.lookie.oenhance.inject.host.HookCompatibility
import com.lookie.oenhance.inject.host.HostProfile

internal data class HookRejection(
    val featureId: String,
    val adapterId: String,
    val reasons: List<String>,
)

internal data class HookInstallPlan(
    val registrations: List<HookRegistration>,
    val deferred: List<DeferredHookRegistration>,
    val rejected: List<HookRejection>,
)

internal data class DeferredHookRegistration(
    val registration: HookRegistration,
    val reasons: List<String>,
)

internal class HookRegistration(
    val specification: HookAdapterSpec,
    val processScope: HookProcessScope,
    private val factory: (HostProfile) -> OEnhanceHooker,
) {
    fun instantiate(profile: HostProfile): OEnhanceHooker =
        factory(profile).also { hooker ->
            hooker.bindAdapter(specification, profile)
        }
}

internal sealed interface HookProcessScope {
    data object System : HookProcessScope

    data class App(val packageName: String) : HookProcessScope

    data object AnyScopedApp : HookProcessScope

    fun matches(profile: HostProfile): Boolean =
        when (this) {
            System -> profile.isSystemServer
            is App ->
                !profile.isSystemServer &&
                    profile.packageName == packageName
            AnyScopedApp ->
                !profile.isSystemServer &&
                    !profile.isModuleProcess
        }
}

internal object HookRegistry {
    fun plan(profile: HostProfile): HookInstallPlan {
        val registrations = registrations(profile)
        val accepted = mutableListOf<HookRegistration>()
        val deferred = mutableListOf<DeferredHookRegistration>()
        val rejected = mutableListOf<HookRejection>()
        registrations.forEach { registration ->
            val assessment =
                registration.specification.compatibility.assess(profile)
            if (assessment.supported) {
                accepted += registration
            } else if (assessment.shouldDefer) {
                deferred +=
                    DeferredHookRegistration(
                        registration = registration,
                        reasons = assessment.deferredReasons,
                    )
            } else {
                rejected +=
                    HookRejection(
                        featureId = registration.specification.featureId,
                        adapterId = registration.specification.adapterId,
                        reasons = assessment.reasons,
                    )
            }
        }
        if (CaptureProfiles.select(profile) == null) {
            rejected +=
                HookRejection(
                    featureId = "allow_screen_capture",
                    adapterId = "capture-api-unsupported",
                    reasons =
                        listOf(
                            "Android API ${profile.androidApi} 没有截屏录屏适配器",
                        ),
                )
        }
        return HookInstallPlan(
            registrations = accepted,
            deferred = deferred,
            rejected = rejected,
        )
    }

    private fun registrations(profile: HostProfile): List<HookRegistration> {
        val registrations = mutableListOf<HookRegistration>()
        registrations +=
            system(
                feature = "disable_three_finger_ai_memory",
                adapter = "three-finger-memory-api33",
                activationFeature = EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY,
            ) { SystemServerThreeFingerMemoryHook() }
        registrations +=
            system(
                feature = "allow_all_apps_floating_window",
                adapter = "flexible-window-api33",
                activationFeature = EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW,
            ) { SystemServerFlexibleWindowSupportHook() }
        registrations +=
            system(
                feature = "allow_all_apps_split_screen",
                adapter = "split-screen-api33",
                activationFeature = EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN,
            ) { SystemServerSplitScreenSupportHook() }
        registrations +=
            system(
                feature = "force_dark_all_apps",
                adapter = "system-dark-mode-all-apps-api33",
                activationFeature = EnhancementFeature.FORCE_DARK_ALL_APPS,
            ) { SystemServerForceDarkAllAppsHook() }
        registrations +=
            system(
                feature = "remove_hearing_safety_reminder",
                adapter = "system-hearing-safety-api33",
                activationFeature = EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER,
            ) { SystemServerHearingSafetyHook() }
        registrations +=
            system(
                feature = "scope_restart",
                adapter = "system-scope-restart-api33",
                alwaysActive = true,
            ) { SystemServerScopeRestartHook() }
        registrations +=
            system(
                specification = CorePatchProfiles.systemServer,
            ) { CorePatchSystemServerHook() }
        registrations +=
            system(
                specification = CorePatchProfiles.sharedUser,
            ) { CorePatchSharedUserHook() }
        CaptureProfiles.select(profile)?.let { capture ->
            registrations +=
                HookRegistration(
                    specification = CaptureProfiles.systemSpec(capture),
                    processScope = HookProcessScope.System,
                    factory = {
                        ScreenCaptureSystemServerHook(capture.platform)
                    },
                )
        }
        registrations +=
            app(
                packageName = LAUNCHER_PACKAGE,
                feature = "launcher_recent_tasks",
                adapter = "launcher-recent-tasks-api33",
                activationFeature = EnhancementFeature.SHOW_RECENT_MEMORY_INFO,
            ) { LauncherRecentTasksHook() }
        registrations +=
            app(
                packageName = LAUNCHER_PACKAGE,
                feature = "recent_app_icon_details",
                adapter = "launcher-recent-app-details-api33",
                activationFeature = EnhancementFeature.RECENT_APP_ICON_DETAILS,
            ) { LauncherRecentAppDetailsHook() }
        registrations +=
            app(
                packageName = LAUNCHER_PACKAGE,
                feature = "multi_window_launcher",
                adapter = "launcher-multi-trigger-api33",
                activationFeature = EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN,
            ) { LauncherMultiTriggerPanelHook() }
        registrations +=
            app(
                packageName = SETTINGS_PACKAGE,
                feature = "status_bar_seconds",
                adapter = "settings-clock-seconds-api33",
                activationFeature = EnhancementFeature.STATUS_BAR_SECONDS,
            ) { SettingsClockSecondsHook() }
        registrations +=
            app(
                packageName = SETTINGS_PACKAGE,
                feature = "force_dark_all_apps",
                adapter = "settings-dark-mode-all-apps-api33",
                activationFeature = EnhancementFeature.FORCE_DARK_ALL_APPS,
            ) { SettingsForceDarkAllAppsHook() }
        registrations +=
            app(
                packageName = SYSTEM_UI_PACKAGE,
                feature = "status_bar_seconds",
                adapter = "system-ui-clock-seconds-api33",
                activationFeature = EnhancementFeature.STATUS_BAR_SECONDS,
            ) { SystemUiClockSecondsHook() }
        registrations +=
            app(
                packageName = SYSTEM_UI_PACKAGE,
                feature = "status_bar_icon_sort",
                adapter = "system-ui-status-bar-icon-sort-api33",
                activationFeature = EnhancementFeature.STATUS_BAR_ICON_SORT,
            ) { SystemUiStatusBarIconSortHook() }
        registrations +=
            app(
                packageName = SYSTEM_UI_PACKAGE,
                feature = "network_speed_refresh_1s",
                adapter = "system-ui-network-speed-api33",
                activationFeature = EnhancementFeature.NETWORK_SPEED_REFRESH_1S,
            ) { SystemUiNetworkSpeedRefreshHook() }
        registrations +=
            app(
                packageName = SYSTEM_UI_PACKAGE,
                feature = "remove_hearing_safety_reminder",
                adapter = "system-ui-hearing-safety-api33",
                activationFeature = EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER,
            ) { SystemUiHearingSafetyHook() }
        registrations +=
            app(
                packageName = SYSTEM_UI_PACKAGE,
                feature = "dark_splash",
                adapter = "system-ui-dark-splash-api33",
                activationFeature = EnhancementFeature.DARK_SPLASH,
            ) { SystemUiDarkSplashHook() }
        registrations +=
            app(
                packageName = PACKAGE_INSTALLER_PACKAGE,
                feature = "skip_installer_scan",
                adapter = "installer-scan-api33",
                activationFeature = EnhancementFeature.SKIP_INSTALLER_SCAN,
            ) { InstallerScanHook() }
        registrations +=
            app(
                packageName = PACKAGE_INSTALLER_PACKAGE,
                feature = "remove_installer_downgrade_restriction",
                adapter = "installer-downgrade-api33",
                activationFeature =
                    EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION,
            ) { InstallerDowngradeHook() }
        registrations +=
            app(
                packageName = SUBSYSTEM_PACKAGE,
                feature = "remove_vpn_network_warning",
                adapter = "vpn-subsystem-api33",
                activationFeature = EnhancementFeature.REMOVE_VPN_NETWORK_WARNING,
            ) { VpnNetworkWarningHook() }
        registrations +=
            app(
                packageName = NETWORK_SERVICE_PACKAGE,
                feature = "remove_vpn_network_warning",
                adapter = "vpn-dialog-api33",
                activationFeature = EnhancementFeature.REMOVE_VPN_NETWORK_WARNING,
            ) { VpnWarningDialogHook() }
        registrations +=
            app(
                packageName = XIAOBU_KEYBOARD_PACKAGE,
                feature = "xiaobu_material",
                adapter = XiaobuHostProfiles.current.adapterId,
                compatibility = XiaobuHostProfiles.current.compatibility,
                activationFeature = EnhancementFeature.XIAOBU_MATERIAL,
            ) { XiaobuMaterialHook() }
        CaptureProfiles.select(profile)?.let { capture ->
            registrations +=
                HookRegistration(
                    specification =
                        CaptureProfiles.clientSpec(
                            capture,
                            profile.packageName,
                        ),
                    processScope = HookProcessScope.AnyScopedApp,
                    factory = {
                        ScreenCaptureClientHook(capture.platform)
                    },
                )
        }
        return registrations.filter { registration ->
            registration.processScope.matches(profile)
        }
    }

    private fun system(
        feature: String,
        adapter: String,
        activationFeature: EnhancementFeature? = null,
        alwaysActive: Boolean = false,
        factory: (HostProfile) -> OEnhanceHooker,
    ): HookRegistration =
        system(
            specification =
                HookAdapterSpec(
                    featureId = feature,
                    adapterId = adapter,
                    activationFeature = activationFeature,
                    alwaysActive = alwaysActive,
                ),
            factory = factory,
        )

    private fun system(
        specification: HookAdapterSpec,
        factory: (HostProfile) -> OEnhanceHooker,
    ): HookRegistration =
        HookRegistration(
            specification = specification,
            processScope = HookProcessScope.System,
            factory = factory,
        )

    private fun app(
        packageName: String,
        feature: String,
        adapter: String,
        compatibility: HookCompatibility = HookCompatibility(),
        activationFeature: EnhancementFeature,
        factory: (HostProfile) -> OEnhanceHooker,
    ): HookRegistration =
        HookRegistration(
            specification =
                HookAdapterSpec(
                    featureId = feature,
                    adapterId = adapter,
                    compatibility = compatibility,
                    activationFeature = activationFeature,
                ),
            processScope = HookProcessScope.App(packageName),
            factory = factory,
        )
}
