package com.lookie.oenhance.inject

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import com.lookie.oenhance.contract.AppSelectionKey
import com.lookie.oenhance.contract.AppSelectionMode
import com.lookie.oenhance.contract.EnhancementSettings

internal object DarkSplashTargetPolicy {
    private const val SETTINGS_PACKAGE = "com.android.settings"
    private const val SYSTEM_APP_FLAGS =
        ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP

    fun shouldDeferToColorOs(
        uiMode: Int,
        applicationFlags: Int,
        packageName: String?,
        excluded: Boolean = false,
    ): Boolean =
        excluded ||
            (
                isNightMode(uiMode) &&
            (
                packageName == SETTINGS_PACKAGE ||
                    applicationFlags and SYSTEM_APP_FLAGS != 0
            )
            )

    fun isExcluded(
        settings: EnhancementSettings,
        context: Context?,
        activityInfo: ActivityInfo? = null,
    ): Boolean {
        val applicationInfo =
            activityInfo?.applicationInfo ?: context?.applicationInfo ?: return false
        val userId = applicationInfo.uid / 100000
        return shouldExcludeByScope(settings, applicationInfo.packageName, userId)
    }

    fun shouldExcludeByScope(
        settings: EnhancementSettings,
        packageName: String,
        userId: Int,
    ): Boolean =
        when (settings.darkSplashSelectionMode) {
            AppSelectionMode.ALL_APPS ->
                settings.isAppSelected(
                    key = AppSelectionKey.DARK_SPLASH_EXCLUDED_APPS,
                    packageName = packageName,
                    userId = userId,
                )
            AppSelectionMode.SELECTED_APPS ->
                !settings.isAppSelected(
                    key = AppSelectionKey.DARK_SPLASH_APPS,
                    packageName = packageName,
                    userId = userId,
                )
        }

    fun isNightMode(uiMode: Int): Boolean =
        (uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    fun shouldHandle(
        uiMode: Int,
        applicationFlags: Int,
        packageName: String?,
        excluded: Boolean = false,
    ): Boolean =
        !excluded &&
            isNightMode(uiMode) &&
            !shouldDeferToColorOs(
                uiMode = uiMode,
                applicationFlags = applicationFlags,
                packageName = packageName,
                excluded = excluded,
            )
}
