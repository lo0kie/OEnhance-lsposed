package com.lookie.oenhance.platform

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.lookie.oenhance.contract.FeatureDestination
import com.lookie.oenhance.contract.OEnhanceLog

class AndroidFeatureDestinationLauncher(
    context: Context,
) {
    private val applicationContext = context.applicationContext

    fun supportedDestinations(): Set<FeatureDestination> {
        val supported =
            resolvers
                .filter { resolver ->
                    resolver.isSupported(applicationContext)
                }.mapTo(mutableSetOf()) { resolver ->
                    resolver.destination
                }
        OEnhanceLog.i("可用功能目标页：${supported.joinToString()}")
        return supported
    }

    fun open(destination: FeatureDestination): Boolean {
        val resolver =
            resolvers.firstOrNull { candidate ->
                candidate.destination == destination
            }
        if (resolver == null || !resolver.isSupported(applicationContext)) {
            OEnhanceLog.w("功能目标页不受当前系统支持：$destination")
            return false
        }
        val intent = resolver.createIntent(applicationContext)
        if (intent == null) {
            OEnhanceLog.w("无法创建功能目标页 Intent：$destination")
            return false
        }
        return runCatching {
            applicationContext.startActivity(
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            OEnhanceLog.i("已打开功能目标页：$destination")
            true
        }.onFailure { error ->
            OEnhanceLog.w("打开功能目标页失败：$destination", error)
        }.getOrDefault(false)
    }

    private val resolvers: List<DestinationResolver> =
        listOf(
            SettingsActionResolver(
                destination = FeatureDestination.STATUS_BAR_TIME_DISPLAY,
                action = "oplus.intent.settings.action.STATUS_BAR_ICON_MANAGER",
            ),
            ThirdPartyDarkModeResolver(),
            LauncherRecentTaskManagementResolver(),
        )
}

private interface DestinationResolver {
    val destination: FeatureDestination

    fun isSupported(context: Context): Boolean

    fun createIntent(context: Context): Intent?
}

private abstract class ColorOs17SettingsResolver(
    final override val destination: FeatureDestination,
) : DestinationResolver {
    final override fun isSupported(context: Context): Boolean =
        isSupportedColorOs17Settings(context) &&
            createIntent(context).resolveActivity(context.packageManager) != null

    abstract override fun createIntent(context: Context): Intent
}

private class SettingsActionResolver(
    destination: FeatureDestination,
    private val action: String,
) : ColorOs17SettingsResolver(destination) {
    override fun createIntent(context: Context): Intent =
        Intent(action).apply {
            setPackage(SETTINGS_PACKAGE)
            addCategory(Intent.CATEGORY_DEFAULT)
        }
}

private class ThirdPartyDarkModeResolver :
    ColorOs17SettingsResolver(FeatureDestination.THIRD_PARTY_DARK_MODE) {
    override fun createIntent(context: Context): Intent =
        Intent(DARK_MODE_SETTINGS_ACTION).apply {
            setPackage(SETTINGS_PACKAGE)
            addCategory(Intent.CATEGORY_DEFAULT)
            putExtra(EXTRA_SHOW_FRAGMENT, THIRD_PARTY_DARK_MODE_FRAGMENT)
        }
}

private class LauncherRecentTaskManagementResolver : DestinationResolver {
    override val destination = FeatureDestination.RECENT_TASK_MANAGEMENT

    override fun isSupported(context: Context): Boolean =
        createIntent(context).resolveActivity(context.packageManager)?.packageName ==
            LAUNCHER_PACKAGE

    override fun createIntent(context: Context): Intent =
        Intent(LAUNCHER_LOCK_SETTINGS_ACTION).apply {
            setPackage(LAUNCHER_PACKAGE)
            addCategory(Intent.CATEGORY_DEFAULT)
        }
}

internal fun isSupportedColorOs17Settings(
    sdkInt: Int = Build.VERSION.SDK_INT,
    settingsVersionCode: Long,
): Boolean = sdkInt == 37 && settingsVersionCode == SUPPORTED_SETTINGS_VERSION_CODE

private fun isSupportedColorOs17Settings(context: Context): Boolean =
    runCatching {
        val packageInfo =
            context.packageManager.getPackageInfo(
                SETTINGS_PACKAGE,
                PackageManager.PackageInfoFlags.of(0),
            )
        isSupportedColorOs17Settings(
            sdkInt = Build.VERSION.SDK_INT,
            settingsVersionCode = packageInfo.longVersionCode,
        )
    }.getOrDefault(false)

private const val SETTINGS_PACKAGE = "com.android.settings"
private const val LAUNCHER_PACKAGE = "com.android.launcher"
private const val SUPPORTED_SETTINGS_VERSION_CODE = 17_000_000L
private const val DARK_MODE_SETTINGS_ACTION = "oplus.intent.action.DARKMODE_SETTINGS_ACTIVITY"
private const val LAUNCHER_LOCK_SETTINGS_ACTION =
    "com.android.launcher.action.quickstep.LOCK_SETTINGS"
private const val EXTRA_SHOW_FRAGMENT = ":settings:show_fragment"
private const val THIRD_PARTY_DARK_MODE_FRAGMENT =
    "com.oplus.settings.feature.display.darkmode.ui.DarkModeApplicationManageFragment"
