package com.lookie.oenhance.inject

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
