package com.lookie.oenhance.inject

import android.content.pm.ApplicationInfo
import com.lookie.oenhance.contract.MODULE_PACKAGE
import com.lookie.oenhance.contract.SYSTEM_FRAMEWORK_PACKAGE
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DarkModeInstalledAppPolicyTest {
    @Test
    fun `regular third party package is eligible`() {
        assertTrue(DarkModeInstalledAppPolicy.isEligible("com.example.app", 0))
    }

    @Test
    fun `system and updated system packages are excluded`() {
        assertFalse(
            DarkModeInstalledAppPolicy.isEligible(
                "com.example.system",
                ApplicationInfo.FLAG_SYSTEM,
            ),
        )
        assertFalse(
            DarkModeInstalledAppPolicy.isEligible(
                "com.example.updated",
                ApplicationInfo.FLAG_UPDATED_SYSTEM_APP,
            ),
        )
    }

    @Test
    fun `module and system framework are excluded`() {
        assertFalse(DarkModeInstalledAppPolicy.isEligible(MODULE_PACKAGE, 0))
        assertFalse(DarkModeInstalledAppPolicy.isEligible(SYSTEM_FRAMEWORK_PACKAGE, 0))
    }

    @Test
    fun `all apps default off and only a user click turns one app on`() {
        assertFalse(
            DarkModeInstalledAppPolicy.shouldUseDark(
                openByUser = false,
            ),
        )
        assertTrue(
            DarkModeInstalledAppPolicy.shouldUseDark(
                openByUser = true,
            ),
        )
    }
}
