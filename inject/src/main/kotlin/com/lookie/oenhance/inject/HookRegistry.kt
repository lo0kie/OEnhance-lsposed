package com.lookie.oenhance.inject

import com.lookie.oenhance.contract.GALLERY_PACKAGE
import com.lookie.oenhance.contract.FILE_MANAGER_PACKAGE
import com.lookie.oenhance.contract.SCREEN_RECOGNITION_PACKAGE
import com.lookie.oenhance.contract.LAUNCHER_PACKAGE
import com.lookie.oenhance.contract.NETWORK_SERVICE_PACKAGE
import com.lookie.oenhance.contract.PACKAGE_INSTALLER_PACKAGE
import com.lookie.oenhance.contract.PHONE_MANAGER_PACKAGE
import com.lookie.oenhance.contract.SETTINGS_PACKAGE
import com.lookie.oenhance.contract.SUBSYSTEM_PACKAGE
import com.lookie.oenhance.contract.SYSTEM_UI_PACKAGE
import com.lookie.oenhance.contract.TETHERING_PACKAGE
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
import com.lookie.oenhance.inject.feature.xiaobu.XiaobuFontWeightHook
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
            ) { SystemServerThreeFingerMemoryHook() }
        registrations +=
            system(
                feature = "remove_app_clone_limit",
                adapter = "app-clone-limit-api37",
            ) { SystemServerAppCloneLimitHook() }
        registrations +=
            system(
                feature = "allow_all_apps_clone",
                adapter = "app-clone-all-api37",
            ) { SystemServerAllowAllAppsCloneHook() }
        registrations +=
            system(
                feature = "allow_all_apps_floating_window",
                adapter = "flexible-window-api33",
            ) { SystemServerFlexibleWindowSupportHook() }
        registrations +=
            system(
                feature = "allow_all_apps_split_screen",
                adapter = "split-screen-api33",
            ) { SystemServerSplitScreenSupportHook() }
        registrations +=
            system(
                feature = "force_dark_all_apps",
                adapter = "system-dark-mode-all-apps-api33",
            ) { SystemServerForceDarkAllAppsHook() }
        registrations +=
            system(
                feature = "remove_hearing_safety_reminder",
                adapter = "system-hearing-safety-api33",
            ) { SystemServerHearingSafetyHook() }
        registrations +=
            system(
                feature = "hide_developer_mode",
                adapter = "system-hide-developer-mode-api33",
            ) { SystemServerHideDeveloperModeHook() }
        registrations +=
            system(
                feature = "scope_restart",
                adapter = "system-scope-restart-api33",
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
            ) { LauncherRecentTasksHook() }
        registrations +=
            app(
                packageName = LAUNCHER_PACKAGE,
                feature = "recent_app_icon_details",
                adapter = "launcher-recent-app-details-api33",
            ) { LauncherRecentAppDetailsHook() }
        registrations +=
            app(
                packageName = LAUNCHER_PACKAGE,
                feature = "hide_desktop_text",
                adapter = "launcher-hide-desktop-text-api33",
            ) { LauncherHideDesktopTextHook() }
        registrations +=
            app(
                packageName = LAUNCHER_PACKAGE,
                feature = "hide_desktop_apps",
                adapter = "launcher-hide-desktop-apps-api33",
            ) { LauncherHideDesktopAppsHook() }
        registrations +=
            app(
                packageName = LAUNCHER_PACKAGE,
                feature = "multi_window_launcher",
                adapter = "launcher-multi-trigger-api33",
            ) { host ->
                LauncherMultiTriggerPanelHook(
                    LauncherMultiTriggerProfiles.select(host.componentVersion(LAUNCHER_PACKAGE)),
                )
            }
        registrations +=
            app(
                packageName = SETTINGS_PACKAGE,
                feature = "status_bar_seconds",
                adapter = "settings-clock-seconds-api33",
            ) { SettingsClockSecondsHook() }
        registrations +=
            app(
                packageName = SETTINGS_PACKAGE,
                feature = "force_dark_all_apps",
                adapter = "settings-dark-mode-all-apps-api33",
            ) { SettingsForceDarkAllAppsHook() }
        registrations +=
            app(
                packageName = SYSTEM_UI_PACKAGE,
                feature = "status_bar_seconds",
                adapter = "system-ui-clock-seconds-api33",
            ) { SystemUiClockSecondsHook() }
        registrations +=
            app(
                packageName = SYSTEM_UI_PACKAGE,
                feature = "status_bar_icon_sort",
                adapter = "system-ui-status-bar-icon-sort-api33",
            ) { SystemUiStatusBarIconSortHook() }
        registrations +=
            app(
                packageName = SYSTEM_UI_PACKAGE,
                feature = "hide_status_bar_carrier",
                adapter = "system-ui-hide-carrier-api33",
            ) { SystemUiHideCarrierHook() }
        registrations +=
            app(
                packageName = SYSTEM_UI_PACKAGE,
                feature = "hide_data_activity_indicator",
                adapter = "system-ui-hide-data-activity-indicator-api33",
            ) { SystemUiHideDataActivityIndicatorHook() }
        registrations +=
            app(
                packageName = SYSTEM_UI_PACKAGE,
                feature = "hide_selected_notifications",
                adapter = "system-ui-hide-notifications-api33",
            ) { SystemUiHideNotificationHook() }
        registrations +=
            app(
                packageName = SYSTEM_UI_PACKAGE,
                feature = "hide_battery_charging_icon",
                adapter = "system-ui-hide-battery-charging-icon-api33",
            ) { SystemUiBatteryChargingIconHook() }
        registrations +=
            app(
                packageName = SYSTEM_UI_PACKAGE,
                feature = "network_speed_refresh_1s",
                adapter = "system-ui-network-speed-api33",
            ) { SystemUiNetworkSpeedRefreshHook() }
        registrations +=
            app(
                packageName = SYSTEM_UI_PACKAGE,
                feature = "fluid_cloud_auto_hide",
                adapter = "system-ui-fluid-cloud-auto-hide-api37",
            ) { SystemUiFluidCloudAutoHideHook() }
        registrations +=
            app(
                packageName = SYSTEM_UI_PACKAGE,
                feature = "notification_center_date_format",
                adapter = "system-ui-notification-center-date-format-api33",
            ) { SystemUiNotificationCenterDateFormatHook() }
        registrations +=
            app(
                packageName = SYSTEM_UI_PACKAGE,
                feature = "remove_hearing_safety_reminder",
                adapter = "system-ui-hearing-safety-api33",
            ) { SystemUiHearingSafetyHook() }
        registrations +=
            app(
                packageName = SYSTEM_UI_PACKAGE,
                feature = "dark_splash",
                adapter = "system-ui-dark-splash-api33",
            ) { SystemUiDarkSplashHook() }
        registrations +=
            app(
                packageName = PACKAGE_INSTALLER_PACKAGE,
                feature = "skip_installer_scan",
                adapter = "installer-scan-api33",
            ) { InstallerScanHook() }
        registrations +=
            app(
                packageName = PACKAGE_INSTALLER_PACKAGE,
                feature = "remove_installer_downgrade_restriction",
                adapter = "installer-downgrade-api33",
            ) { InstallerDowngradeHook() }
        registrations +=
            app(
                packageName = SUBSYSTEM_PACKAGE,
                feature = "remove_vpn_network_warning",
                adapter = "vpn-subsystem-api33",
            ) { VpnNetworkWarningHook() }
        registrations +=
            app(
                packageName = NETWORK_SERVICE_PACKAGE,
                feature = "remove_vpn_network_warning",
                adapter = "vpn-dialog-api33",
            ) { VpnWarningDialogHook() }
        XiaobuHostProfiles.all.forEach { xiaobu ->
            registrations +=
                app(
                    packageName = XIAOBU_KEYBOARD_PACKAGE,
                    feature = "xiaobu_material",
                    adapter = xiaobu.adapterId,
                    compatibility = xiaobu.compatibility,
                ) { host -> XiaobuMaterialHook(XiaobuHostProfiles.select(host.componentVersion(XIAOBU_KEYBOARD_PACKAGE))) }
        }
        val xiaobuProfile =
            XiaobuHostProfiles.select(
                profile.componentVersion(XIAOBU_KEYBOARD_PACKAGE),
            )
        registrations +=
            app(
                packageName = XIAOBU_KEYBOARD_PACKAGE,
                feature = "xiaobu_font_weight",
                adapter = "xiaobu-font-weight-${xiaobuProfile.adapterId}",
                compatibility = xiaobuProfile.compatibility,
            ) { XiaobuFontWeightHook(xiaobuProfile) }
        registrations +=
            app(
                packageName = GALLERY_PACKAGE,
                feature = "remove_countdown",
                adapter = "gallery-remove-countdown-api33",
            ) { GalleryRemoveCountdownHook() }
        registrations +=
            app(
                packageName = PHONE_MANAGER_PACKAGE,
                feature = "remove_countdown",
                adapter = "phonemanager-remove-countdown-api33",
            ) { PhoneManagerRemoveCountdownHook() }
        registrations +=
            app(
                packageName = FILE_MANAGER_PACKAGE,
                feature = "file_picker_default_files",
                adapter = "file-picker-default-files-api33",
            ) { FilePickerDefaultFilesHook() }
        registrations +=
            app(
                packageName = SCREEN_RECOGNITION_PACKAGE,
                feature = "remove_screen_recognition_privacy_limit",
                adapter = "screen-recognition-privacy-api33",
            ) { ScreenRecognitionPrivacyHook() }
        registrations +=
            app(
                packageName = TETHERING_PACKAGE,
                feature = "vpn_tethering",
                adapter = "tethering-vpn-upstream-api35",
                compatibility =
                    HookCompatibility(
                        androidApi = 35..Int.MAX_VALUE,
                    ),
            ) { TetheringVpnUpstreamHook() }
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
        registrations +=
            HookRegistration(
                specification =
                    HookAdapterSpec(
                        featureId = "disable_app_brightness",
                        adapterId = "disable-app-brightness-session",
                    ),
                processScope = HookProcessScope.System,
                factory = { DisableAppBrightnessHook() },
            )
        return registrations.filter { registration ->
            registration.processScope.matches(profile)
        }
    }

    private fun system(
        feature: String,
        adapter: String,
        factory: (HostProfile) -> OEnhanceHooker,
    ): HookRegistration =
        system(
            specification =
                HookAdapterSpec(
                    featureId = feature,
                    adapterId = adapter,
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
        factory: (HostProfile) -> OEnhanceHooker,
    ): HookRegistration =
        HookRegistration(
            specification =
                HookAdapterSpec(
                    featureId = feature,
                    adapterId = adapter,
                    compatibility = compatibility,
                ),
            processScope = HookProcessScope.App(packageName),
            factory = factory,
        )
}
