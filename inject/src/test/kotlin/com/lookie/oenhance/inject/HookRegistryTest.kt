package com.lookie.oenhance.inject

import com.highcapable.yukihookapi.annotation.xposed.YukiHookLibXposedEntry
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.LAUNCHER_PACKAGE
import com.lookie.oenhance.contract.LsposedScope
import com.lookie.oenhance.contract.NETWORK_SERVICE_PACKAGE
import com.lookie.oenhance.contract.PACKAGE_INSTALLER_PACKAGE
import com.lookie.oenhance.contract.PHONE_MANAGER_PACKAGE
import com.lookie.oenhance.contract.SCREEN_RECOGNITION_PACKAGE
import com.lookie.oenhance.contract.SETTINGS_PACKAGE
import com.lookie.oenhance.contract.SUBSYSTEM_PACKAGE
import com.lookie.oenhance.contract.SYSTEM_UI_PACKAGE
import com.lookie.oenhance.contract.TETHERING_PACKAGE
import com.lookie.oenhance.contract.XIAOBU_KEYBOARD_PACKAGE
import com.lookie.oenhance.inject.host.ComponentVersion
import com.lookie.oenhance.inject.host.HostProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HookRegistryTest {
    @Test
    fun `static module scopes cover every declared feature scope`() {
        val entry =
            requireNotNull(
                YukiHookEntry::class.java.getAnnotation(
                    YukiHookLibXposedEntry::class.java,
                ),
            )

        assertEquals(
            LsposedScope.entries.map { scope -> scope.identifier }.toSet(),
            entry.scope.toSet(),
        )
    }

    @Test
    fun `component gated adapters wait for application package manager`() {
        val plan =
            HookRegistry.plan(
                profile(
                    packageName = XIAOBU_KEYBOARD_PACKAGE,
                    processName = "app",
                    androidApi = 37,
                ).copy(
                    components = emptyMap(),
                    componentResolutionAvailable = false,
                ),
            )

        assertTrue(
            plan.deferred.any { deferred ->
                deferred.registration.specification.adapterId ==
                    "xiaobu-material-coloros17"
            },
        )
    }

    @Test
    fun `xiaobu material selects version isolated adapter`() {
        val legacy =
            HookRegistry.plan(
                profile(XIAOBU_KEYBOARD_PACKAGE, "app", 37).copy(
                    components =
                        mapOf(
                            XIAOBU_KEYBOARD_PACKAGE to
                                ComponentVersion(
                                    packageName = XIAOBU_KEYBOARD_PACKAGE,
                                    versionCode = 1519025,
                                    versionName = "1.9.25.17-mkt",
                                ),
                        ),
                ),
            )
        val v10 =
            HookRegistry.plan(
                profile(XIAOBU_KEYBOARD_PACKAGE, "app", 37).copy(
                    components =
                        mapOf(
                            XIAOBU_KEYBOARD_PACKAGE to
                                ComponentVersion(
                                    packageName = XIAOBU_KEYBOARD_PACKAGE,
                                    versionCode = 1520023,
                                    versionName = "1.10.23.17-mkt",
                                ),
                        ),
                ),
            )
        val legacyAdapters =
            legacy.registrations
                .filter { it.specification.featureId == "xiaobu_material" }
                .map { it.specification.adapterId }
        val v10Adapters =
            v10.registrations
                .filter { it.specification.featureId == "xiaobu_material" }
                .map { it.specification.adapterId }

        assertEquals(listOf("xiaobu-material-coloros17"), legacyAdapters)
        assertEquals(listOf("xiaobu-material-coloros17-v10"), v10Adapters)
    }

    @Test
    fun `launcher multi trigger profiles are version isolated`() {
        assertEquals("w", LauncherMultiTriggerProfiles.select(170030012).refreshMethod)
        assertEquals("o", LauncherMultiTriggerProfiles.select(170060003).refreshMethod)
    }

    @Test
    fun `system server selects api37 capture adapter and core patch installers`() {
        val plan = HookRegistry.plan(profile("android", "system", 37))
        val adapters = plan.registrations.map { it.specification.adapterId }

        assertTrue("capture-system-api37" in adapters)
        assertTrue("corepatch-system-server-api33-plus" in adapters)
        assertTrue("corepatch-shared-user-api33-plus" in adapters)
        assertTrue(plan.registrations.all { it.processScope == HookProcessScope.System })
    }

    @Test
    fun `screenshot process selects client adapter for its android version`() {
        val plan = HookRegistry.plan(profile("com.oplus.screenshot", "app", 34))
        val adapters = plan.registrations.map { it.specification.adapterId }

        assertTrue("capture-client-api34" in adapters)
        assertTrue(plan.registrations.all { it.processScope != HookProcessScope.System })
    }

    @Test
    fun `unsupported android version is rejected instead of loaded`() {
        val plan = HookRegistry.plan(profile("com.example", "app", 32))

        assertTrue(plan.registrations.isEmpty())
        assertTrue(plan.rejected.isNotEmpty())
        assertTrue(plan.rejected.all { it.reasons.isNotEmpty() })
    }

    @Test
    fun `every registered adapter declares its feature and adapter id`() {
        val profiles =
            listOf(
                profile("android", "system", 37),
                profile("com.oplus.screenshot", "app", 37),
                profile(LAUNCHER_PACKAGE, "app", 37),
                profile(SETTINGS_PACKAGE, "app", 37),
                profile(SYSTEM_UI_PACKAGE, "app", 37),
                profile(PACKAGE_INSTALLER_PACKAGE, "app", 37),
                profile(SUBSYSTEM_PACKAGE, "app", 37),
                profile(NETWORK_SERVICE_PACKAGE, "app", 37),
                profile(XIAOBU_KEYBOARD_PACKAGE, "app", 37),
                profile(TETHERING_PACKAGE, "com.android.networkstack.process", 37),
            )

        profiles.forEach { host ->
            val registrations = HookRegistry.plan(host).registrations
            assertTrue(host.packageName, registrations.isNotEmpty())
            assertTrue(
                host.packageName,
                registrations.all { registration ->
                    registration.specification.featureId.isNotBlank() &&
                        registration.specification.adapterId.isNotBlank()
                },
            )
        }
    }

    @Test
    fun `launcher memory and scope restart use the expected activation policy`() {
        val system = HookRegistry.plan(profile("android", "system", 37))
        val launcher = HookRegistry.plan(profile(LAUNCHER_PACKAGE, "app", 37))

        val scopeRestart =
            system.registrations.single { it.specification.featureId == "scope_restart" }
        val recentMemory =
            launcher.registrations.single {
                it.specification.featureId == "launcher_recent_tasks"
            }
        val recentAppDetails =
            launcher.registrations.single {
                it.specification.featureId == "recent_app_icon_details"
            }

        assertTrue(scopeRestart.instantiate(profile("android", "system", 37)).featureSpec.alwaysActive)
        assertTrue(
            recentMemory.instantiate(profile(LAUNCHER_PACKAGE, "app", 37)).featureSpec.feature ==
                EnhancementFeature.SHOW_RECENT_MEMORY_INFO,
        )
        assertTrue(
            recentAppDetails.instantiate(profile(LAUNCHER_PACKAGE, "app", 37)).featureSpec.feature ==
                EnhancementFeature.RECENT_APP_ICON_DETAILS,
        )
    }

    @Test
    fun `settings dark mode list follows the all apps dark feature`() {
        val settings = HookRegistry.plan(profile(SETTINGS_PACKAGE, "app", 37))
        val darkModeList =
            settings.registrations.single {
                it.specification.adapterId == "settings-dark-mode-all-apps-api33"
            }

        assertTrue(
            darkModeList
                .instantiate(profile(SETTINGS_PACKAGE, "app", 37))
                .featureSpec
                .feature ==
                EnhancementFeature.FORCE_DARK_ALL_APPS,
        )
    }

    @Test
    fun `system ui dark splash uses its own switch and process scope`() {
        val systemUi = HookRegistry.plan(profile(SYSTEM_UI_PACKAGE, "app", 37))
        val darkSplash =
            systemUi.registrations.single {
                it.specification.adapterId == "system-ui-dark-splash-api33"
            }

        assertTrue(
            darkSplash
                .instantiate(profile(SYSTEM_UI_PACKAGE, "app", 37))
                .featureSpec
                .feature ==
                EnhancementFeature.DARK_SPLASH,
        )
        assertTrue(darkSplash.processScope == HookProcessScope.App(SYSTEM_UI_PACKAGE))
    }

    @Test
    fun `system ui status bar icon sort uses its own switch and process scope`() {
        val systemUi = HookRegistry.plan(profile(SYSTEM_UI_PACKAGE, "app", 37))
        val statusBarIconSort =
            systemUi.registrations.single {
                it.specification.adapterId ==
                    "system-ui-status-bar-icon-sort-api33"
            }

        assertTrue(
            statusBarIconSort.specification.featureId == "status_bar_icon_sort",
        )
        assertTrue(
            statusBarIconSort.processScope ==
                HookProcessScope.App(SYSTEM_UI_PACKAGE),
        )
    }

    @Test
    fun `system ui hide carrier uses its own switch and process scope`() {
        val systemUi = HookRegistry.plan(profile(SYSTEM_UI_PACKAGE, "app", 37))
        val hideCarrier =
            systemUi.registrations.single {
                it.specification.adapterId == "system-ui-hide-carrier-api33"
            }

        assertTrue(
            hideCarrier
                .instantiate(profile(SYSTEM_UI_PACKAGE, "app", 37))
                .featureSpec
                .feature ==
                EnhancementFeature.HIDE_STATUS_BAR_CARRIER,
        )
        assertTrue(
            hideCarrier.processScope ==
                HookProcessScope.App(SYSTEM_UI_PACKAGE),
        )
    }

    @Test
    fun `system ui hide data activity indicator uses always active hook`() {
        val profile = profile(SYSTEM_UI_PACKAGE, "app", 37)
        val hook =
            HookRegistry.plan(profile).registrations.single {
                it.specification.adapterId ==
                    "system-ui-hide-data-activity-indicator-api33"
            }
        val instance = hook.instantiate(profile)

        assertEquals(
            "hide_data_activity_indicator",
            hook.specification.featureId,
        )
        assertTrue(instance is SystemUiHideDataActivityIndicatorHook)
        assertTrue(instance.featureSpec.alwaysActive)
        assertEquals(
            HookProcessScope.App(SYSTEM_UI_PACKAGE),
            hook.processScope,
        )
    }

    @Test
    fun `system ui notification center date format uses always active hook`() {
        val profile = profile(SYSTEM_UI_PACKAGE, "app", 37)
        val hook =
            HookRegistry.plan(profile).registrations.single {
                it.specification.adapterId ==
                    "system-ui-notification-center-date-format-api33"
            }
        val instance = hook.instantiate(profile)

        assertEquals(
            "notification_center_date_format",
            hook.specification.featureId,
        )
        assertTrue(instance is SystemUiNotificationCenterDateFormatHook)
        assertTrue(instance.featureSpec.alwaysActive)
        assertEquals(
            HookProcessScope.App(SYSTEM_UI_PACKAGE),
            hook.processScope,
        )
    }

    @Test
    fun `system ui hide notifications uses its own switch and process scope`() {
        val systemUi = HookRegistry.plan(profile(SYSTEM_UI_PACKAGE, "app", 37))
        val hideNotifications =
            systemUi.registrations.single {
                it.specification.adapterId == "system-ui-hide-notifications-api33"
            }

        assertTrue(
            hideNotifications
                .instantiate(profile(SYSTEM_UI_PACKAGE, "app", 37))
                .featureSpec
                .feature ==
                EnhancementFeature.HIDE_SELECTED_NOTIFICATIONS,
        )
        assertTrue(
            hideNotifications.processScope ==
                HookProcessScope.App(SYSTEM_UI_PACKAGE),
        )
    }

    @Test
    fun `screen recognition privacy limit uses its own switch and process scope`() {
        val screenRecognition =
            HookRegistry.plan(
                profile(SCREEN_RECOGNITION_PACKAGE, "app", 37),
            )
        val privacyHook =
            screenRecognition.registrations.single {
                it.specification.adapterId == "screen-recognition-privacy-api33"
            }

        assertTrue(
            privacyHook
                .instantiate(profile(SCREEN_RECOGNITION_PACKAGE, "app", 37))
                .featureSpec
                .feature ==
                EnhancementFeature.REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT,
        )
        assertTrue(
            privacyHook.processScope ==
                HookProcessScope.App(SCREEN_RECOGNITION_PACKAGE),
        )
    }

    @Test
    fun `launcher hide desktop apps uses its own switch and process scope`() {
        val launcher = profile(LAUNCHER_PACKAGE, "app", 37)
        val hideDesktopApps =
            HookRegistry.plan(launcher).registrations.single {
                it.specification.adapterId == "launcher-hide-desktop-apps-api33"
            }

        assertTrue(
            hideDesktopApps.instantiate(launcher).featureSpec.feature ==
                EnhancementFeature.HIDE_DESKTOP_APPS,
        )
        assertEquals(
            HookProcessScope.App(LAUNCHER_PACKAGE),
            hideDesktopApps.processScope,
        )
    }

    @Test
    fun `phone manager allowlist countdown uses remove countdown feature and process scope`() {
        val phoneManager = profile(PHONE_MANAGER_PACKAGE, "app", 37)
        val hook =
            HookRegistry.plan(phoneManager).registrations.single {
                it.specification.adapterId == "phonemanager-remove-countdown-api33"
            }

        assertTrue(
            hook.instantiate(phoneManager).featureSpec.feature ==
                EnhancementFeature.REMOVE_COUNTDOWN,
        )
        assertEquals(
            HookProcessScope.App(PHONE_MANAGER_PACKAGE),
            hook.processScope,
        )
    }

    @Test
    fun `system server hide developer mode uses its own switch and process scope`() {
        val system = profile("android", "system", 37)
        val hideDeveloperMode =
            HookRegistry.plan(system).registrations.single {
                it.specification.adapterId == "system-hide-developer-mode-api33"
            }

        assertTrue(
            hideDeveloperMode.instantiate(system).featureSpec.feature ==
                EnhancementFeature.HIDE_DEVELOPER_MODE,
        )
        assertTrue(hideDeveloperMode.processScope == HookProcessScope.System)
    }

    @Test
    fun `tethering vpn upstream is always active and api 35 gated`() {
        val host = profile(TETHERING_PACKAGE, "com.android.networkstack.process", 37)
        val registration =
            HookRegistry.plan(host).registrations.single {
                it.specification.adapterId == "tethering-vpn-upstream-api35"
            }

        assertTrue(registration.instantiate(host).featureSpec.alwaysActive)
        assertEquals(
            HookProcessScope.App(TETHERING_PACKAGE),
            registration.processScope,
        )
        assertTrue(
            HookRegistry.plan(
                profile(TETHERING_PACKAGE, "com.android.networkstack.process", 34),
            ).registrations.none { candidate ->
                candidate.specification.adapterId == "tethering-vpn-upstream-api35"
            },
        )
    }

    private fun profile(
        packageName: String,
        processName: String,
        androidApi: Int,
    ): HostProfile =
        HostProfile(
            packageName = packageName,
            processName = processName,
            androidApi = androidApi,
            manufacturer = "OnePlus",
            model = "PLK110",
            oplusRomVersion = "17.0.2",
            oplusRomMajor = 17,
            buildDisplay = "test",
            buildIncremental = "test",
            components =
                mapOf(
                    packageName to
                        ComponentVersion(
                            packageName = packageName,
                            versionCode = 170000000,
                            versionName = "test",
                        ),
                ),
        )
}
