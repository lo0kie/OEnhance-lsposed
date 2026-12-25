package com.lookie.oenhance.inject

import android.app.Activity
import android.content.ContentResolver
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.ref.WeakReference
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicBoolean

private const val LAUNCHER_RECENT_MEMORY_KEY =
    "display_memory_information_recent_task"
private const val LAUNCHER_LOCK_SETTING_ACTIVITY =
    "com.oplus.quickstep.locksetting.ui.LockSettingActivity"
private const val LAUNCHER_CLEAR_ALL_PANEL =
    "com.oplus.quickstep.views.OplusClearAllPanelView"
private const val USER_HANDLE_CURRENT = 0

private object SecureSettingsReader {
    fun getIntForUser(
        resolver: ContentResolver,
        key: String,
        defaultValue: Int,
    ): Int =
        runCatching {
            Settings.Secure::class.java
                .getMethod(
                    "getIntForUser",
                    ContentResolver::class.java,
                    String::class.java,
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                )
                .invoke(
                    null,
                    resolver,
                    key,
                    defaultValue,
                    USER_HANDLE_CURRENT,
                ) as? Int
        }.getOrNull() ?: defaultValue
}

internal class LauncherRecentTasksHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.SHOW_RECENT_MEMORY_INFO)
    @Volatile private var activeManager = WeakReference<Any>(null)
    private val clearAllPanels =
        Collections.newSetFromMap(WeakHashMap<View, Boolean>())
    private var syncMemoryInfo: (() -> Unit)? = null
    private var restoreMemoryInfo: (() -> Unit)? = null

    override fun onHookHost() {
        activeManager = WeakReference(null)
        syncMemoryInfo = null
        restoreMemoryInfo = null
        hookMemoryInfo()
        refreshLockSettingActivity()
    }

    override fun restoreNativeState() {
        restoreMemoryInfo?.invoke()
        refreshLockSettingActivity()
        syncMemoryInfo = null
        restoreMemoryInfo = null
        OEnhanceLog.i("最近任务内存信息已恢复系统原生状态")
    }

    override fun onSettingsChanged(
        previous: com.lookie.oenhance.contract.EnhancementSettings?,
        current: com.lookie.oenhance.contract.EnhancementSettings,
    ) {
        if (previous == null && current.showRecentMemoryInfoEnabled) {
            syncMemoryInfo?.invoke()
        }
    }

    private fun hookMemoryInfo() {
        val manager = loadVariant(
            ColorOsTargets.LAUNCHER_RECENT_MEMORY_MANAGER_PJD110 to
                ColorOsTargets.LAUNCHER_RECENT_MEMORY_UPDATE_METHOD_PJD110,
            ColorOsTargets.LAUNCHER_RECENT_MEMORY_MANAGER_PLK110 to
                ColorOsTargets.LAUNCHER_RECENT_MEMORY_UPDATE_METHOD_PLK110,
            ColorOsTargets.LAUNCHER_RECENT_MEMORY_MANAGER_PLK110_TOP to
                ColorOsTargets.LAUNCHER_RECENT_MEMORY_UPDATE_METHOD_PLK110,
        ) ?: run {
            OEnhanceLog.w("未找到 Launcher 内存信息管理器")
            return
        }
        val detailFieldName =
            if (manager.first == ColorOsTargets.LAUNCHER_RECENT_MEMORY_MANAGER_PJD110) {
                ColorOsTargets.LAUNCHER_RECENT_MEMORY_DETAIL_FIELD_PJD110
            } else {
                ColorOsTargets.LAUNCHER_RECENT_MEMORY_DETAIL_FIELD_PLK110
            }
        val allowFieldName =
            if (manager.first == ColorOsTargets.LAUNCHER_RECENT_MEMORY_MANAGER_PJD110) {
                ColorOsTargets.LAUNCHER_RECENT_MEMORY_ALLOW_FIELD_PJD110
            } else {
                ColorOsTargets.LAUNCHER_RECENT_MEMORY_ALLOW_FIELD_PLK110
            }
        val settingsFieldName =
            if (manager.first == ColorOsTargets.LAUNCHER_RECENT_MEMORY_MANAGER_PJD110) {
                ColorOsTargets.LAUNCHER_RECENT_MEMORY_SETTINGS_FIELD_PJD110
            } else {
                ColorOsTargets.LAUNCHER_RECENT_MEMORY_SETTINGS_FIELD_PLK110
            }
        val updateMethod =
            HostReflection.findMethod(manager.second, manager.third, parameterCount = 0)
                ?: run {
                    OEnhanceLog.w("未找到 Launcher 内存信息开关刷新入口")
                    return
                }
        val allowField = HostReflection.findField(manager.second, allowFieldName)
        val settingsField = HostReflection.findField(manager.second, settingsFieldName)
        val detailField = HostReflection.findField(manager.second, detailFieldName)
        val managerInstance =
            manager.second.let { type ->
                val instanceField =
                    HostReflection.findField(type, "p")
                        ?: HostReflection.findField(type, "f33297p")
                        ?: HostReflection.findField(type, "a")
                        ?: HostReflection.findField(type, "f33297q")
                instanceField?.takeIf { Modifier.isStatic(it.modifiers) }?.get(null)
            }
        val clearAllPanelType =
            runCatching { hostLoader.loadClass(LAUNCHER_CLEAR_ALL_PANEL) }.getOrNull()
        val clearAllPanelRefresh =
            clearAllPanelType?.let { type ->
                HostReflection.findMethod(type, "y", parameterCount = 1) { method ->
                    method.parameterTypes.singleOrNull() ==
                        Boolean::class.javaPrimitiveType
                }
            }
        if (clearAllPanelType == null || clearAllPanelRefresh == null) {
            OEnhanceLog.w("未找到最近任务内存面板刷新入口")
        } else {
            hookMethod(clearAllPanelRefresh).intercept { param ->
                val result = param.callOriginal()
                param.instanceOrNull<View>()?.let(::rememberClearAllPanel)
                result
            }
        }
        if (allowField == null || settingsField == null || detailField == null) {
            OEnhanceLog.w("未找到 Launcher 内存信息管理器字段")
            return
        }
        if (managerInstance != null) {
            activeManager = WeakReference(managerInstance)
        }
        val applied = AtomicBoolean(false)
        syncMemoryInfo = {
            if (session.isEffective(EnhancementFeature.SHOW_RECENT_MEMORY_INFO)) {
                activeManager.get()?.let { instance ->
                    applyEnabledState(instance, allowField, detailField)
                }
                refreshClearAllPanels(clearAllPanelType, clearAllPanelRefresh)
            }
        }
        restoreMemoryInfo = {
            restoreOriginalState(allowField, settingsField, detailField)
            refreshClearAllPanels(clearAllPanelType, clearAllPanelRefresh)
        }
        hookMethod(updateMethod).intercept { param ->
            val result = param.callOriginal()
            val instance = param.instanceOrNull<Any>() ?: return@intercept result
            activeManager = WeakReference(instance)
            val enabled =
                session.isEffective(EnhancementFeature.SHOW_RECENT_MEMORY_INFO)
            if (enabled) {
                applyEnabledState(instance, allowField, detailField)
            }
            if (instance === managerInstance &&
                enabled &&
                applied.compareAndSet(false, true)
            ) {
                OEnhanceLog.i(
                    "已启用系统最近任务内存信息",
                )
            }
        }
        OEnhanceLog.i(
            "Launcher 内存信息 Hook 安装完成：${manager.second.name}#${manager.third}, " +
                "panelRefresh=$clearAllPanelRefresh",
        )
    }

    private fun rememberClearAllPanel(panel: View) {
        synchronized(clearAllPanels) {
            clearAllPanels.add(panel)
        }
    }

    private fun refreshClearAllPanels(
        panelType: Class<*>?,
        updateMethod: Method?,
    ) {
        if (panelType == null || updateMethod == null) return
        Handler(Looper.getMainLooper()).post {
            runCatching {
                    val panels = collectClearAllPanels(panelType)
                    panels.forEach { panel ->
                        HostReflection.invoke(panel, updateMethod, false)
                        panel.requestLayout()
                        panel.invalidate()
                    }
                    OEnhanceLog.i("已刷新最近任务内存面板：count=${panels.size}")
                }
                .onFailure { error ->
                    OEnhanceLog.w("刷新最近任务内存面板失败", error)
                }
        }
    }

    private fun collectClearAllPanels(panelType: Class<*>): List<View> {
        val result = LinkedHashSet<View>()
        synchronized(clearAllPanels) {
            clearAllPanels.filterNotNullTo(result)
        }
        currentActivities()
            .mapNotNull { activity ->
                runCatching { activity.window?.decorView }.getOrNull()
            }
            .forEach { root ->
                collectPanels(root, panelType, result)
            }
        return result.toList()
    }

    private fun collectPanels(
        view: View,
        panelType: Class<*>,
        result: MutableSet<View>,
    ) {
        if (panelType.isInstance(view)) {
            rememberClearAllPanel(view)
            result.add(view)
        }
        if (view !is ViewGroup) return
        for (index in 0 until view.childCount) {
            collectPanels(view.getChildAt(index), panelType, result)
        }
    }

    private fun applyEnabledState(
        instance: Any,
        allowField: Field,
        detailField: Field,
    ) {
        runCatching {
            allowField.setBoolean(instance, true)
            detailField.setBoolean(instance, true)
        }.onFailure { error ->
            OEnhanceLog.w("同步系统内存信息开关失败", error)
        }
    }

    private fun restoreOriginalState(
        allowField: Field,
        settingsField: Field,
        detailField: Field,
    ) {
        val instance = activeManager.get() ?: return
        val context =
            runCatching {
                settingsField.get(instance) as? Context
            }.getOrNull() ?: hostApplication ?: return
        val nativeState = resolveNativeState(context)
        runCatching {
            allowField.setBoolean(instance, nativeState.allowInMemory)
            detailField.setBoolean(instance, nativeState.detailInMemory)
        }.onFailure { error ->
            OEnhanceLog.w("恢复系统内存信息开关失败", error)
        }
        OEnhanceLog.i(
            "最近任务内存信息已按原生规则恢复：" +
                "allow=${nativeState.allowInMemory}, " +
                "detail=${nativeState.detailInMemory}",
        )
    }

    private fun resolveNativeState(context: Context): NativeMemoryState {
        val firstApiLevel =
            runCatching {
                Class.forName("android.os.SystemProperties")
                    .getMethod(
                        "getInt",
                        String::class.java,
                        Int::class.javaPrimitiveType,
                    )
                    .invoke(null, "ro.product.first_api_level", 0) as? Int
            }.getOrNull() ?: 0
        val allowInMemory =
            when {
                firstApiLevel > 34 -> false
                firstApiLevel > 0 -> true
                else -> {
                    SecureSettingsReader.getIntForUser(
                        context.contentResolver,
                        "allow_memory_info_display",
                        -1,
                    ) == 1
                }
            }
        val detailSetting =
            runCatching {
                Settings.Secure.getInt(
                    context.contentResolver,
                    LAUNCHER_RECENT_MEMORY_KEY,
                    0,
                )
            }.getOrDefault(0) == 1
        return NativeMemoryState(
            allowInMemory = allowInMemory,
            detailInMemory = allowInMemory && detailSetting,
        )
    }

    private fun refreshLockSettingActivity() {
        Handler(Looper.getMainLooper()).post {
            runCatching {
                    currentActivities().forEach { activity ->
                        if (
                            activity.javaClass.name ==
                                LAUNCHER_LOCK_SETTING_ACTIVITY &&
                                !activity.isDestroyed &&
                                !activity.isFinishing
                        ) {
                            OEnhanceLog.i("刷新最近任务管理页面")
                            activity.recreate()
                        }
                    }
                }
                .onFailure { error ->
                    OEnhanceLog.w("刷新最近任务管理页面失败", error)
                }
        }
    }

    private fun currentActivities(): List<Activity> =
        runCatching {
                val threadClass = Class.forName("android.app.ActivityThread")
                val thread =
                    threadClass
                        .getMethod("currentActivityThread")
                        .invoke(null)
                val activitiesField =
                    threadClass.getDeclaredField("mActivities").apply {
                        isAccessible = true
                    }
                val activities =
                    activitiesField.get(thread) as? Map<*, *>
                        ?: return@runCatching emptyList()
                activities.values.mapNotNull { record ->
                    val activityField =
                        record?.javaClass?.getDeclaredField("activity")?.apply {
                            isAccessible = true
                        } ?: return@mapNotNull null
                    activityField.get(record) as? Activity
                }
            }
            .getOrDefault(emptyList())

    private fun loadVariant(vararg candidates: Pair<String, String>): Triple<String, Class<*>, String>? {
        for ((className, methodName) in candidates) {
            val type = runCatching { hostLoader.loadClass(className) }.getOrNull() ?: continue
            return Triple(className, type, methodName)
        }
        return null
    }
}

private data class NativeMemoryState(
    val allowInMemory: Boolean,
    val detailInMemory: Boolean,
)
