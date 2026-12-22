package com.lookie.oenhance.contract

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScopeRestartContractTest {
    @Test
    fun `restart whitelist contains only the five configured app scopes`() {
        assertEquals(
            listOf(
                "com.android.systemui",
                "com.android.settings",
                "com.android.packageinstaller",
                "com.oplus.subsys",
                "com.oplus.nas",
            ),
            ScopeRestartContract.RESTARTABLE_SCOPE_PACKAGES,
        )
    }

    @Test
    fun `restart whitelist never overlaps protected system and module processes`() {
        assertEquals(
            setOf(
                "android",
                "system",
                MODULE_PACKAGE,
                "org.lsposed.manager",
                "org.lsposed.lspd",
                "lspd",
                "system_server",
                "zygote",
                "zygote64",
            ),
            ScopeRestartContract.PROTECTED_PACKAGES,
        )
        assertTrue(
            ScopeRestartContract.RESTARTABLE_SCOPE_PACKAGES
                .intersect(ScopeRestartContract.PROTECTED_PACKAGES)
                .isEmpty(),
        )
        assertTrue(
            ScopeRestartContract.APP_SCOPE_PACKAGES
                .intersect(ScopeRestartContract.PROTECTED_PACKAGES)
                .isEmpty(),
        )
        assertEquals(
            ScopeRestartContract.APP_SCOPE_PACKAGES,
            ScopeRestartContract.RESTARTABLE_SCOPE_PACKAGES,
        )
        assertTrue(
            ScopeRestartContract.RESTARTABLE_SCOPE_PACKAGES.all(
                ScopeRestartContract::isRestartable,
            ),
        )
        ScopeRestartContract.PROTECTED_PACKAGES.forEach { packageName ->
            assertFalse(ScopeRestartContract.isRestartable(packageName))
        }
    }

    @Test
    fun `restart command rejects lookalike package names`() {
        assertFalse(ScopeRestartContract.isRestartable("com.android.settings.intelligence"))
        assertFalse(ScopeRestartContract.isRestartable("com.android.systemui.plugin"))
        assertFalse(ScopeRestartContract.isRestartable("com.oplus.nas.extra"))
        assertFalse(ScopeRestartContract.isRestartable(" com.android.settings"))
    }

    @Test
    fun `restart action stays under the module package namespace`() {
        assertEquals(
            "io.github.lo0kie.oenhance.RESTART_SCOPE_APPS",
            ScopeRestartContract.ACTION_RESTART_SCOPE_APPS,
        )
    }
}
