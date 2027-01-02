package com.lookie.oenhance.contract

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScopeRestartContractTest {
    @Test
    fun `restart whitelist contains every supported application scope`() {
        assertEquals(
            listOf(
                "com.android.systemui",
                "com.android.launcher",
                "com.android.settings",
                "com.android.packageinstaller",
                "com.oplus.subsys",
                "com.oplus.nas",
                "com.oplus.screenshot",
                "com.oplus.appplatform",
                "com.oplus.screenrecorder",
                "com.oplus.keyboard",
                "com.coloros.gallery3d",
                "com.coloros.phonemanager",
                "com.coloros.filemanager",
                "com.coloros.colordirectservice",
                "system",
            ),
            ScopeRestartContract.RESTARTABLE_SCOPE_PACKAGES,
        )
    }

    @Test
    fun `application restart scopes are derived from declared lsposed scopes`() {
        assertEquals(
            LsposedScope.entries
                .filter { scope -> scope != LsposedScope.SYSTEM_FRAMEWORK }
                .map { scope -> scope.identifier },
            ScopeRestartContract.APP_SCOPE_PACKAGES,
        )
    }

    @Test
    fun `restart whitelist never overlaps protected system and module processes`() {
        assertEquals(
            setOf(
                "android",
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
            ScopeRestartContract.APP_SCOPE_PACKAGES + SYSTEM_FRAMEWORK_SCOPE,
            ScopeRestartContract.RESTART_DIALOG_PACKAGES,
        )
        assertEquals(
            ScopeRestartContract.RESTART_DIALOG_PACKAGES.filterNot { packageName ->
                packageName in ScopeRestartContract.UNSAFE_RESTART_PACKAGES
            },
            ScopeRestartContract.RESTARTABLE_SCOPE_PACKAGES,
        )
        assertTrue(
            ScopeRestartContract.RESTARTABLE_SCOPE_PACKAGES
                .intersect(ScopeRestartContract.UNSAFE_RESTART_PACKAGES)
                .isEmpty(),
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
        assertFalse(ScopeRestartContract.isRestartable("com.android.networkstack"))
        assertFalse(ScopeRestartContract.isRestartable(" com.android.settings"))
    }

    @Test
    fun `tethering is shown but never restartable because it shares the network stack process`() {
        assertTrue(TETHERING_PACKAGE in ScopeRestartContract.APP_SCOPE_PACKAGES)
        assertTrue(TETHERING_PACKAGE in ScopeRestartContract.RESTART_DIALOG_PACKAGES)
        assertTrue(TETHERING_PACKAGE in ScopeRestartContract.UNSAFE_RESTART_PACKAGES)
        assertFalse(ScopeRestartContract.isRestartable(TETHERING_PACKAGE))
        assertFalse(TETHERING_PACKAGE in ScopeRestartContract.RESTARTABLE_SCOPE_PACKAGES)
        assertTrue(
            ScopeRestartContract.normalizeRestartPackages(
                listOf(TETHERING_PACKAGE, SYSTEM_UI_PACKAGE),
            ) == listOf(SYSTEM_UI_PACKAGE),
        )
        assertTrue(
            ScopeRestartContract.normalizeScopedRestartPackages(
                requestedPackageNames = listOf(TETHERING_PACKAGE),
                selectedScopePackages = setOf(TETHERING_PACKAGE),
            ).isEmpty(),
        )
    }

    @Test
    fun `restart action stays under the module package namespace`() {
        assertEquals(
            "io.github.lo0kie.oenhance.RESTART_SCOPE_APPS",
            ScopeRestartContract.ACTION_RESTART_SCOPE_APPS,
        )
    }

    @Test
    fun `restart package extra stays under the module package namespace`() {
        assertEquals(
            "io.github.lo0kie.oenhance.extra.RESTART_SCOPE_PACKAGES",
            ScopeRestartContract.EXTRA_SCOPE_PACKAGES,
        )
    }

    @Test
    fun `selected restart packages are filtered and deduplicated`() {
        assertEquals(
            listOf(
                "com.android.settings",
                "com.oplus.keyboard",
            ),
            ScopeRestartContract.normalizeRestartPackages(
                listOf(
                    "com.android.settings",
                    "android",
                    MODULE_PACKAGE,
                    "com.example.unrelated",
                    "com.oplus.keyboard",
                    "com.android.settings",
                ),
            ),
        )
    }

    @Test
    fun `empty restart selection stays empty`() {
        assertTrue(ScopeRestartContract.normalizeRestartPackages(emptyList()).isEmpty())
    }

    @Test
    fun `scoped restart packages require a current LSPosed selection`() {
        assertEquals(
            listOf(
                "com.android.settings",
                "com.oplus.keyboard",
            ),
            ScopeRestartContract.normalizeScopedRestartPackages(
                requestedPackageNames =
                    listOf(
                        "com.android.settings",
                        "com.oplus.keyboard",
                        "com.oplus.nas",
                    ),
                selectedScopePackages =
                    setOf(
                        "com.android.settings",
                        "com.oplus.keyboard",
                    ),
            ),
        )
    }

    @Test
    fun `scoped restart packages exclude protected packages even when selected`() {
        assertEquals(
            listOf("system", "com.android.settings"),
            ScopeRestartContract.normalizeScopedRestartPackages(
                requestedPackageNames =
                    listOf(
                        "android",
                        "system",
                        MODULE_PACKAGE,
                        "org.lsposed.manager",
                        "com.android.settings",
                    ),
                selectedScopePackages =
                    setOf(
                        "android",
                        "system",
                        MODULE_PACKAGE,
                        "org.lsposed.manager",
                        "com.android.settings",
                    ),
            ),
        )
    }

    @Test
    fun `scoped restart packages are deduplicated in request order`() {
        assertEquals(
            listOf(
                "com.oplus.keyboard",
                "com.android.settings",
            ),
            ScopeRestartContract.normalizeScopedRestartPackages(
                requestedPackageNames =
                    listOf(
                        "com.oplus.keyboard",
                        "com.android.settings",
                        "com.oplus.keyboard",
                        "com.android.settings",
                    ),
                selectedScopePackages =
                    setOf(
                        "com.android.settings",
                        "com.oplus.keyboard",
                    ),
            ),
        )
    }

    @Test
    fun `empty scoped restart inputs stay empty`() {
        assertTrue(
            ScopeRestartContract.normalizeScopedRestartPackages(
                requestedPackageNames = emptyList(),
                selectedScopePackages =
                    ScopeRestartContract.RESTARTABLE_SCOPE_PACKAGES.toSet(),
            ).isEmpty(),
        )
        assertTrue(
            ScopeRestartContract.normalizeScopedRestartPackages(
                requestedPackageNames = ScopeRestartContract.RESTARTABLE_SCOPE_PACKAGES,
                selectedScopePackages = emptySet(),
            ).isEmpty(),
        )
    }
}
