package com.lookie.oenhance.inject

import android.content.pm.ApplicationInfo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DarkSplashTargetPolicyTest {
    @Test
    fun `night system app splash is left to ColorOS`() {
        assertTrue(
            DarkSplashTargetPolicy.shouldDeferToColorOs(
                uiMode = 0x21,
                applicationFlags = ApplicationInfo.FLAG_SYSTEM,
                packageName = "com.android.settings",
            ),
        )
    }

    @Test
    fun `night third party splash remains handled`() {
        assertFalse(
            DarkSplashTargetPolicy.shouldDeferToColorOs(
                uiMode = 0x21,
                applicationFlags = 0,
                packageName = "com.example.app",
            ),
        )
    }

    @Test
    fun `light system app splash remains handled`() {
        assertFalse(
            DarkSplashTargetPolicy.shouldDeferToColorOs(
                uiMode = 0x11,
                applicationFlags = ApplicationInfo.FLAG_SYSTEM,
                packageName = "com.android.settings",
            ),
        )
    }

    @Test
    fun `settings fallback is deferred without system flag`() {
        assertTrue(
            DarkSplashTargetPolicy.shouldDeferToColorOs(
                uiMode = 0x21,
                applicationFlags = 0,
                packageName = "com.android.settings",
            ),
        )
    }
}
