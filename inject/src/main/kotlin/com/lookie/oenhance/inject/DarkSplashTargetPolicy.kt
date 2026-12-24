package com.lookie.oenhance.inject

import android.content.pm.ApplicationInfo
import android.content.res.Configuration

internal object DarkSplashTargetPolicy {
    private const val SETTINGS_PACKAGE = "com.android.settings"
    private const val SYSTEM_APP_FLAGS =
        ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP

    fun shouldDeferToColorOs(
        uiMode: Int,
        applicationFlags: Int,
        packageName: String?,
    ): Boolean =
        isNightMode(uiMode) &&
            (
                packageName == SETTINGS_PACKAGE ||
                    applicationFlags and SYSTEM_APP_FLAGS != 0
            )

    fun isNightMode(uiMode: Int): Boolean =
        (uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
}
