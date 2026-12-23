package com.lookie.oenhance.inject

import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.LAUNCHER_PACKAGE
import com.lookie.oenhance.contract.NETWORK_SERVICE_PACKAGE
import com.lookie.oenhance.contract.PACKAGE_INSTALLER_PACKAGE
import com.lookie.oenhance.contract.SETTINGS_PACKAGE
import com.lookie.oenhance.contract.SUBSYSTEM_PACKAGE
import com.lookie.oenhance.contract.SYSTEM_UI_PACKAGE
import com.lookie.oenhance.contract.XIAOBU_KEYBOARD_PACKAGE
import com.lookie.oenhance.inject.host.ComponentVersion
import com.lookie.oenhance.inject.host.HostProfile
import org.junit.Assert.assertTrue
import org.junit.Test

class HookRegistryTest {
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
    fun `every registered adapter declares its activation policy`() {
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
            )

        profiles.forEach { host ->
            val registrations = HookRegistry.plan(host).registrations
            assertTrue(host.packageName, registrations.isNotEmpty())
            assertTrue(
                host.packageName,
                registrations.all { registration ->
                    registration.specification.alwaysActive ||
                        registration.specification.activationFeature != null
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

        assertTrue(scopeRestart.specification.alwaysActive)
        assertTrue(
            recentMemory.specification.activationFeature ==
                EnhancementFeature.SHOW_RECENT_MEMORY_INFO,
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
