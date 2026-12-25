package com.lookie.oenhance.inject

import android.content.pm.ApplicationInfo
import com.lookie.oenhance.contract.AppSelection
import com.lookie.oenhance.contract.AppSelectionKey
import com.lookie.oenhance.contract.AppSelectionMode
import com.lookie.oenhance.contract.EnhancementSettings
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

    @Test
    fun `dark splash only applies in night mode`() {
        assertTrue(
            DarkSplashTargetPolicy.shouldHandle(
                uiMode = 0x21,
                applicationFlags = 0,
                packageName = "com.example.app",
            ),
        )
        assertFalse(
            DarkSplashTargetPolicy.shouldHandle(
                uiMode = 0x11,
                applicationFlags = 0,
                packageName = "com.example.app",
            ),
        )
        assertFalse(
            DarkSplashTargetPolicy.shouldHandle(
                uiMode = 0x21,
                applicationFlags = ApplicationInfo.FLAG_SYSTEM,
                packageName = "com.android.settings",
            ),
        )
        assertFalse(
            DarkSplashTargetPolicy.shouldHandle(
                uiMode = 0x21,
                applicationFlags = 0,
                packageName = "com.example.app",
                excluded = true,
            ),
        )
    }

    @Test
    fun `selected apps mode only handles explicitly selected packages`() {
        val target = AppSelection("com.example.app", 10)
        val settings =
            EnhancementSettings(
                darkSplashSelectionMode = AppSelectionMode.SELECTED_APPS,
                darkSplashApps = setOf(target),
            )

        assertFalse(
            DarkSplashTargetPolicy.shouldExcludeByScope(
                settings = settings,
                packageName = target.packageName,
                userId = target.userId,
            ),
        )
        assertTrue(
            DarkSplashTargetPolicy.shouldExcludeByScope(
                settings = settings,
                packageName = "com.other.app",
                userId = 10,
            ),
        )
        assertFalse(
            DarkSplashTargetPolicy.shouldExcludeByScope(
                settings =
                    settings.withSelectionMode(
                        AppSelectionKey.DARK_SPLASH_APPS,
                        AppSelectionMode.ALL_APPS,
                    ),
                packageName = "com.other.app",
                userId = 10,
            ),
        )
        assertTrue(
            DarkSplashTargetPolicy.shouldExcludeByScope(
                settings =
                    EnhancementSettings(
                        darkSplashSelectionMode = AppSelectionMode.ALL_APPS,
                        darkSplashExcludedApps = setOf(target),
                    ),
                packageName = target.packageName,
                userId = target.userId,
            ),
        )
    }
}
