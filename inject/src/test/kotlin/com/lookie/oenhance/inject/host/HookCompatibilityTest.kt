package com.lookie.oenhance.inject.host

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HookCompatibilityTest {
    @Test
    fun `compatibility checks api rom and component version together`() {
        val profile =
            hostProfile(
                androidApi = 37,
                romMajor = 17,
                componentVersion = 170011008,
            )
        val compatibility =
            HookCompatibility(
                androidApi = 37..Int.MAX_VALUE,
                oplusRomMajor = 17..18,
                components =
                    listOf(
                        ComponentVersionRange(
                            packageName = "com.oplus.screenshot",
                            versionCode = 170000000L..170099999L,
                        ),
                    ),
            )

        assertTrue(compatibility.assess(profile).supported)
        assertFalse(
            compatibility
                .assess(
                    hostProfile(
                        androidApi = 36,
                        romMajor = 17,
                        componentVersion = 170011008,
                    ),
                )
                .supported,
        )
        assertFalse(
            compatibility
                .assess(
                    hostProfile(
                        androidApi = 37,
                        romMajor = 16,
                        componentVersion = 170011008,
                    ),
                )
                .supported,
        )
        assertFalse(
            compatibility
                .assess(
                    hostProfile(
                        androidApi = 37,
                        romMajor = 17,
                        componentVersion = 160000000,
                    ),
                )
                .supported,
        )
    }

    private fun hostProfile(
        androidApi: Int,
        romMajor: Int,
        componentVersion: Long,
    ): HostProfile =
        HostProfile(
            packageName = "com.oplus.screenshot",
            processName = "com.oplus.screenshot",
            androidApi = androidApi,
            manufacturer = "OnePlus",
            model = "PLK110",
            oplusRomVersion = "$romMajor.0.2",
            oplusRomMajor = romMajor,
            buildDisplay = "test",
            buildIncremental = "test",
            components =
                mapOf(
                    "com.oplus.screenshot" to
                        ComponentVersion(
                            packageName = "com.oplus.screenshot",
                            versionCode = componentVersion,
                            versionName = "test",
                        ),
                ),
        )
}
