package com.lookie.oenhance.inject

import android.content.ComponentName
import android.os.Handler
import android.os.Looper
import com.lookie.oenhance.contract.AppSelection
import com.lookie.oenhance.contract.AppSelectionKey
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

private const val LAUNCHER_APP_FILTER_CLASS =
    "com.android.launcher3.OplusAppFilter"
private const val LAUNCHER_BG_DATA_MODEL_CLASS =
    "com.android.launcher3.model.BgDataModel"
private const val LAUNCHER_APP_STATE_CLASS =
    "com.android.launcher3.LauncherAppState"
private const val ITEM_INFO_CLASS =
    "com.android.launcher3.model.data.ItemInfo"
private const val ITEM_TYPE_APPLICATION = 0
private const val RELOAD_DEBOUNCE_MILLIS = 350L

/**
 * 隐藏桌面应用：
 * - BgDataModel#addItem 跳过所选应用的 Workspace / 文件夹 / 热座模型项，不改数据库；
 * - OplusAppFilter#shouldShowApp(ComponentName, UserHandle) 过滤应用抽屉列表；
 * - 设置变更后在主线程请求 LauncherModel#forceReload()，让桌面与应用抽屉重新加载。
 */
internal class LauncherHideDesktopAppsHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec =
        FeatureSpec(EnhancementFeature.HIDE_DESKTOP_APPS)

    @Volatile private var currentSettings = EnhancementSettings()
    @Volatile private var disposed = false
    private val installedLogged = AtomicBoolean(false)
    private val forceReloadMissingLogged = AtomicBoolean(false)
    private val hiddenLogged = ConcurrentHashMap.newKeySet<String>()

    private val mainHandler by lazy(LazyThreadSafetyMode.NONE) {
        Handler(Looper.getMainLooper())
    }
    private val reloadRunnable = Runnable {
        if (!disposed) {
            forceReloadLauncher()
        }
    }

    private var itemTypeField: Field? = null
    private var userField: Field? = null
    private var targetComponentMethod: Method? = null
    private var targetPackageMethod: Method? = null

    override fun onHookHost() {
        disposed = false
        currentSettings = session.snapshot()
        hiddenLogged.clear()
        hookAppFilter()
        hookWorkspaceModel()
        if (installedLogged.compareAndSet(false, true)) {
            OEnhanceLog.i("隐藏桌面应用 Hook 安装完成")
        }
    }

    override fun onSettingsChanged(
        previous: EnhancementSettings?,
        current: EnhancementSettings,
    ) {
        val previousHidden = effectiveHiddenSelections(previous)
        val currentHidden = effectiveHiddenSelections(current)
        currentSettings = current
        if (previousHidden == currentHidden) return
        OEnhanceLog.i(
            "隐藏桌面应用设置更新：enabled=${current.hideDesktopAppsEnabled}, " +
                "count=${currentHidden.size}",
        )
        hiddenLogged.clear()
        scheduleForceReload("settings")
    }

    override fun restoreNativeState() {
        currentSettings = EnhancementSettings()
        hiddenLogged.clear()
        scheduleForceReload("restore")
    }

    override fun onDispose() {
        disposed = true
        mainHandler.removeCallbacks(reloadRunnable)
    }

    private fun hookAppFilter() {
        val filterClass =
            runCatching { hostLoader.loadClass(LAUNCHER_APP_FILTER_CLASS) }.getOrNull()
        if (filterClass == null) {
            OEnhanceLog.w("未找到 $LAUNCHER_APP_FILTER_CLASS")
            return
        }
        val shouldShowApp =
            HostReflection.findMethod(filterClass, "shouldShowApp", parameterCount = 2) { method ->
                method.parameterTypes[0] == ComponentName::class.java &&
                    method.parameterTypes[1].name == "android.os.UserHandle"
            }
        if (shouldShowApp == null) {
            OEnhanceLog.w("未找到 OplusAppFilter#shouldShowApp(ComponentName, UserHandle)")
            return
        }
        hookMethod(shouldShowApp).intercept { param ->
            val original = param.callOriginal() as? Boolean ?: false
            if (!original) return@intercept false
            val component = param.args.getOrNull(0) as? ComponentName
                ?: return@intercept original
            // WidgetsModel 等组件选择器会传 null user，不在这里过滤，避免误隐藏应用小组件。
            val userHandle = param.args.getOrNull(1) ?: return@intercept original
            val userId = userIdentifier(userHandle)
            if (!shouldHide(component.packageName, userId, "app-filter")) {
                return@intercept original
            }
            false
        }
    }

    private fun hookWorkspaceModel() {
        val modelClass =
            runCatching { hostLoader.loadClass(LAUNCHER_BG_DATA_MODEL_CLASS) }.getOrNull()
        if (modelClass == null) {
            OEnhanceLog.w("未找到 $LAUNCHER_BG_DATA_MODEL_CLASS")
            return
        }
        val itemInfoClass =
            runCatching { hostLoader.loadClass(ITEM_INFO_CLASS) }.getOrNull()
        if (itemInfoClass != null) {
            itemTypeField = HostReflection.findField(itemInfoClass, "itemType")
            userField = HostReflection.findField(itemInfoClass, "user")
            targetComponentMethod =
                HostReflection.findMethod(itemInfoClass, "getTargetComponent", parameterCount = 0)
            targetPackageMethod =
                HostReflection.findMethod(itemInfoClass, "getTargetPackage", parameterCount = 0)
        } else {
            OEnhanceLog.w("未找到 $ITEM_INFO_CLASS")
        }
        val addItem =
            HostReflection.findMethod(modelClass, "addItem", parameterCount = 4)
        if (addItem == null) {
            OEnhanceLog.w("未找到 BgDataModel#addItem(Context, ItemInfo, boolean, LoaderMemoryLogger)")
            return
        }
        hookMethod(addItem).intercept { param ->
            val itemInfo = param.args.getOrNull(1)
            if (!shouldHideModelItem(itemInfo)) {
                return@intercept param.callOriginal()
            }
            null
        }
    }

    private fun shouldHideModelItem(itemInfo: Any?): Boolean {
        if (itemInfo == null) return false
        val itemClass = itemInfo.javaClass
        val itemType =
            runCatching { itemTypeField?.getInt(itemInfo) }.getOrNull() ?: return false
        // 只隐藏应用本体（ITEM_TYPE_APPLICATION=0），不处理快捷方式（6）与深链（1）。
        if (itemType != ITEM_TYPE_APPLICATION) return false
        val component =
            runCatching { targetComponentMethod?.invoke(itemInfo) as? ComponentName }.getOrNull()
        val packageName =
            component?.packageName
                ?: runCatching { targetPackageMethod?.invoke(itemInfo) as? String }.getOrNull()
                ?: return false
        val user = runCatching { userField?.get(itemInfo) }.getOrNull()
        return shouldHide(packageName, userIdentifier(user), "workspace")
    }

    private fun shouldHide(
        packageName: String,
        userId: Int?,
        source: String,
    ): Boolean {
        val settings = currentSettings
        if (!settings.hideDesktopAppsEnabled) return false
        if (
            !settings.isAppSelected(
                AppSelectionKey.HIDE_DESKTOP_APPS,
                packageName,
                userId,
            )
        ) {
            return false
        }
        val key = "$userId:$packageName"
        if (hiddenLogged.add(key)) {
            OEnhanceLog.i("隐藏桌面应用：命中 $packageName@$userId（$source）")
        }
        return true
    }

    private fun effectiveHiddenSelections(
        settings: EnhancementSettings?,
    ): Set<AppSelection> {
        if (settings == null || !settings.hideDesktopAppsEnabled) return emptySet()
        return settings.hideDesktopApps
    }

    private fun userIdentifier(userHandle: Any?): Int? =
        runCatching {
                userHandle?.javaClass?.getMethod("getIdentifier")?.invoke(userHandle) as? Int
            }
            .getOrNull()

    private fun scheduleForceReload(reason: String) {
        if (disposed) return
        mainHandler.removeCallbacks(reloadRunnable)
        OEnhanceLog.i("隐藏桌面应用：计划重载桌面（$reason）")
        mainHandler.postDelayed(reloadRunnable, RELOAD_DEBOUNCE_MILLIS)
    }

    private fun forceReloadLauncher() {
        runCatching {
                val appStateClass = hostLoader.loadClass(LAUNCHER_APP_STATE_CLASS)
                val getInstanceNoCreate =
                    HostReflection.findMethod(appStateClass, "getInstanceNoCreate", parameterCount = 0)
                val appState = getInstanceNoCreate?.invoke(null)
                if (appState == null) {
                    OEnhanceLog.d { "隐藏桌面应用：LauncherAppState 尚未创建，跳过重载" }
                    return
                }
                val model =
                    HostReflection.findMethod(appState.javaClass, "getModel", parameterCount = 0)
                        ?.invoke(appState)
                if (model == null) {
                    OEnhanceLog.w("隐藏桌面应用：取不到 LauncherModel")
                    return
                }
                val forceReload =
                    HostReflection.findMethod(model.javaClass, "forceReload", parameterCount = 0)
                if (forceReload == null) {
                    if (forceReloadMissingLogged.compareAndSet(false, true)) {
                        OEnhanceLog.w("隐藏桌面应用：未找到 LauncherModel#forceReload")
                    }
                    return
                }
                forceReload.invoke(model)
                OEnhanceLog.i("隐藏桌面应用：已请求桌面重载")
            }
            .onFailure { error ->
                OEnhanceLog.w("隐藏桌面应用：桌面重载失败", error)
            }
    }
}
