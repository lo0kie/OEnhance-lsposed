package com.lookie.oenhance.inject

import android.content.ContentResolver
import android.content.Context
import android.provider.Settings
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import java.util.concurrent.atomic.AtomicBoolean

private const val USER_HANDLE_CURRENT = 0
private const val ALLOW_MEMORY_INFO_UNSET = -1

private object SecureSettingsBridge {
    fun getIntForUser(resolver: ContentResolver, key: String, def: Int): Int =
        (call("getIntForUser", resolver, key, def) as? Int) ?: def

    fun putIntForUser(resolver: ContentResolver, key: String, value: Int): Boolean =
        call("putIntForUser", resolver, key, value) as? Boolean == true

    fun deleteForUser(resolver: ContentResolver, key: String): Boolean =
        runCatching {
            Settings.Secure::class.java
                .getMethod(
                    "deleteForUser",
                    ContentResolver::class.java,
                    String::class.java,
                    Int::class.javaPrimitiveType,
                )
                .invoke(null, resolver, key, USER_HANDLE_CURRENT) as? Boolean == true
        }.getOrNull() == true

    private fun call(
        name: String,
        resolver: ContentResolver,
        key: String,
        value: Int,
    ): Any? =
        runCatching {
            Settings.Secure::class.java
                .getMethod(
                    name,
                    ContentResolver::class.java,
                    String::class.java,
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                )
                .invoke(null, resolver, key, value, USER_HANDLE_CURRENT)
        }.getOrNull()
}

internal class LauncherRecentTasksHook : OEnhanceHooker() {
    private var syncMemoryInfo: (() -> Unit)? = null
    private var restoreMemoryInfo: (() -> Unit)? = null

    override fun onHookHost() {
        syncMemoryInfo = null
        restoreMemoryInfo = {
            applyMemoryInfoStateByContext(
                context = hostApplication,
                enabled = false,
            )
        }
        hookMemoryInfo()
    }

    override fun restoreNativeState() {
        restoreMemoryInfo?.invoke()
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
        val detailFieldName =
            if (manager.first == ColorOsTargets.LAUNCHER_RECENT_MEMORY_MANAGER_PJD110) {
                ColorOsTargets.LAUNCHER_RECENT_MEMORY_DETAIL_FIELD_PJD110
            } else {
                ColorOsTargets.LAUNCHER_RECENT_MEMORY_DETAIL_FIELD_PLK110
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
                    HostReflection.findField(type, "f33297p")
                        ?: HostReflection.findField(type, "a")
                        ?: HostReflection.findField(type, "f33297q")
                instanceField?.takeIf { Modifier.isStatic(it.modifiers) }?.get(null)
            }
        if (allowField == null || settingsField == null || detailField == null) {
            OEnhanceLog.w("未找到 Launcher 内存信息管理器字段")
            return
        }
        val applied = AtomicBoolean(false)
        val applyState: (Boolean) -> Unit = { enabled ->
            if (managerInstance != null) {
                applyMemoryInfoState(
                    managerInstance = managerInstance,
                    allowField = allowField,
                    settingsField = settingsField,
                    detailField = detailField,
                    enabled = enabled,
                )
            } else {
                applyMemoryInfoStateByContext(
                    context = hostApplication,
                    enabled = enabled,
                )
            }
        }
        syncMemoryInfo = {
            applyState(reader.isEffective(EnhancementFeature.SHOW_RECENT_MEMORY_INFO))
        }
        restoreMemoryInfo = { applyState(false) }
        hookMethod(updateMethod).intercept { param ->
            val result = param.callOriginal()
            val instance = param.instanceOrNull<Any>() ?: return@intercept result
            val enabled = reader.isEffective(EnhancementFeature.SHOW_RECENT_MEMORY_INFO)
            applyMemoryInfoState(
                instance,
                allowField,
                settingsField,
                detailField,
                enabled,
            )
            if (instance === managerInstance &&
                enabled &&
                applied.compareAndSet(false, true)
            ) {
                OEnhanceLog.i(
                    "已启用系统最近任务内存信息",
                )
            }
        }
        OEnhanceLog.i("Launcher 内存信息 Hook 安装完成：${manager.second.name}#${manager.third}")
    }

    private fun applyMemoryInfoState(
        managerInstance: Any,
        allowField: Field,
        settingsField: Field,
        detailField: Field,
        enabled: Boolean,
    ) {
        val context = runCatching { settingsField.get(managerInstance) as? Context }.getOrNull()
            ?: return
        val resolver = context.contentResolver
        val allowCurrent =
            runCatching {
                SecureSettingsBridge.getIntForUser(
                    resolver,
                    ColorOsTargets.LAUNCHER_ALLOW_MEMORY_INFO_KEY,
                    ALLOW_MEMORY_INFO_UNSET,
                )
            }.getOrDefault(ALLOW_MEMORY_INFO_UNSET)
        val memoryCurrent =
            runCatching {
                Settings.Secure.getInt(resolver, ColorOsTargets.LAUNCHER_RECENT_MEMORY_KEY, 0)
            }.getOrDefault(0)
        val allowInMemory = runCatching { allowField.get(managerInstance) as? Boolean }.getOrNull()
        runCatching {
            if (enabled) {
                if (allowCurrent != 1) {
                    SecureSettingsBridge.putIntForUser(
                        resolver,
                        ColorOsTargets.LAUNCHER_ALLOW_MEMORY_INFO_KEY,
                        1,
                    )
                }
                if (memoryCurrent != 1) {
                    Settings.Secure.putInt(resolver, ColorOsTargets.LAUNCHER_RECENT_MEMORY_KEY, 1)
                }
                if (allowInMemory != true) {
                    allowField.setBoolean(managerInstance, true)
                }
                if (runCatching { detailField.getBoolean(managerInstance) }.getOrNull() != true) {
                    detailField.setBoolean(managerInstance, true)
                }
            } else {
                if (allowCurrent == 1) {
                    SecureSettingsBridge.deleteForUser(
                        resolver,
                        ColorOsTargets.LAUNCHER_ALLOW_MEMORY_INFO_KEY,
                    )
                }
                if (memoryCurrent == 1) {
                    Settings.Secure.putInt(resolver, ColorOsTargets.LAUNCHER_RECENT_MEMORY_KEY, 0)
                }
                if (allowInMemory == true) {
                    allowField.setBoolean(managerInstance, false)
                }
                if (runCatching { detailField.getBoolean(managerInstance) }.getOrNull() == true) {
                    detailField.setBoolean(managerInstance, false)
                }
            }
        }.onFailure { error ->
            OEnhanceLog.w("同步系统内存信息开关失败", error)
        }
    }

    private fun applyMemoryInfoStateByContext(
        context: Context?,
        enabled: Boolean,
    ) {
        if (context == null) return
        val resolver = context.contentResolver
        runCatching {
            if (enabled) {
                SecureSettingsBridge.putIntForUser(
                    resolver,
                    ColorOsTargets.LAUNCHER_ALLOW_MEMORY_INFO_KEY,
                    1,
                )
                Settings.Secure.putInt(resolver, ColorOsTargets.LAUNCHER_RECENT_MEMORY_KEY, 1)
            } else {
                SecureSettingsBridge.deleteForUser(
                    resolver,
                    ColorOsTargets.LAUNCHER_ALLOW_MEMORY_INFO_KEY,
                )
                Settings.Secure.putInt(resolver, ColorOsTargets.LAUNCHER_RECENT_MEMORY_KEY, 0)
            }
        }.onFailure { error ->
            OEnhanceLog.w("同步系统内存信息开关失败", error)
        }
        OEnhanceLog.i(
            "已同步系统最近任务内存信息：enabled=$enabled",
        )
    }

    private fun loadVariant(vararg candidates: Pair<String, String>): Triple<String, Class<*>, String>? {
        for ((className, methodName) in candidates) {
            val type = runCatching { hostLoader.loadClass(className) }.getOrNull() ?: continue
            return Triple(className, type, methodName)
        }
        return null
    }
}
