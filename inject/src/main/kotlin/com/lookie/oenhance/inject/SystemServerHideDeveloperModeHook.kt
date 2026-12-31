package com.lookie.oenhance.inject

import android.os.Binder
import android.os.Bundle
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 隐藏开发者模式：在 system_server 内拦截普通应用对 SettingsProvider 的读取。
 *
 * Hook 点选在框架层的 ContentProvider$Transport#call：它位于 boot classpath，
 * system_server 在任意时刻都能挂载与移除（功能支持运行中启停），普通应用读取
 * Settings.Global / Settings.Secure / Settings.System 都会经过这里，且不向目标
 * 应用进程注入任何代码。系统、shell、root 仍读取真实值，开发者选项与
 * USB / 无线调试保持可用。
 *
 * Android 17 的 boot-framework 会把 Transport#call 内联进
 * ContentProviderNative#onTransact，只反优化被调方法本身拦不住内联副本，
 * 因此先反优化分发入口 onTransact 让它回到解释器执行。
 */
internal class SystemServerHideDeveloperModeHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec =
        FeatureSpec(EnhancementFeature.HIDE_DEVELOPER_MODE)
    private val feature = EnhancementFeature.HIDE_DEVELOPER_MODE
    private val appliedLogged = AtomicBoolean(false)

    override fun onHookHost() {
        val transportClass =
            runCatching {
                    hostLoader.loadClass(CONTENT_PROVIDER_TRANSPORT_CLASS)
                }
                .onFailure { error ->
                    OEnhanceLog.e(
                        "未找到系统设置读取入口 ContentProvider\$Transport",
                        error,
                    )
                }
                .getOrNull()
                ?: return
        val callMethods = findCallMethods(transportClass)
        if (callMethods.isEmpty()) {
            OEnhanceLog.w(
                "ContentProvider\$Transport 缺少 call 入口，保留原生开发者模式状态",
            )
            return
        }
        deoptimizeProviderDispatch(hostLoader)
        var installed = 0
        callMethods.forEach { method ->
            runCatching {
                    hookMethod(method).intercept { param ->
                        val setting = hiddenSettingName(param.args)
                        if (setting == null) {
                            return@intercept param.callOriginal()
                        }
                        val uid = Binder.getCallingUid()
                        if (uid % APP_ID_MODULUS < FIRST_APPLICATION_UID) {
                            return@intercept param.callOriginal()
                        }
                        if (!session.isEffective(feature)) {
                            return@intercept param.callOriginal()
                        }
                        logApplied(setting, uid)
                        fakeDisabledBundle()
                    }
                    installed += 1
                }
                .onFailure { error ->
                    OEnhanceLog.w(
                        "安装 ContentProvider\$Transport#" +
                            "${method.parameterTypes.size} 参数 call Hook 失败",
                        error,
                    )
                }
        }
        if (installed > 0) {
            OEnhanceLog.i(
                "隐藏开发者模式 Hook 安装完成：ContentProvider\$Transport#call x$installed",
            )
        } else {
            OEnhanceLog.w("隐藏开发者模式 Hook 未安装，保留原生开发者模式状态")
        }
    }

    /**
     * 反优化 Binder 分发入口，避免 boot-framework 的 AOT 代码里内联了
     * Transport#call 副本导致 Hook 回调被绕过。
     */
    private fun deoptimizeProviderDispatch(loader: ClassLoader) {
        val nativeClass =
            runCatching { loader.loadClass(CONTENT_PROVIDER_NATIVE_CLASS) }
                .getOrNull()
        if (nativeClass == null) {
            OEnhanceLog.w(
                "未找到 ContentProviderNative，跳过分发入口反优化",
            )
            return
        }
        val onTransact =
            nativeClass.declaredMethods.firstOrNull { method ->
                method.name == "onTransact" &&
                    method.parameterTypes.size == ON_TRANSACT_PARAMETER_COUNT
            }
        if (onTransact == null) {
            OEnhanceLog.w(
                "ContentProviderNative 缺少 onTransact，跳过分发入口反优化",
            )
            return
        }
        if (HookRuntime.deoptimize(onTransact)) {
            OEnhanceLog.i(
                "隐藏开发者模式已反优化 ContentProviderNative#onTransact",
            )
        } else {
            OEnhanceLog.w(
                "隐藏开发者模式反优化 ContentProviderNative#onTransact 失败",
            )
        }
    }

    /**
     * call 的签名随 Android 版本变化（String callingPkg / AttributionSource，
     * 可能带 attributionTag），逐个挂上并按参数内容识别，不依赖固定位置。
     */
    private fun findCallMethods(transportClass: Class<*>): List<Method> =
        runCatching { transportClass.declaredMethods.toList() }
            .getOrDefault(emptyList())
            .filter { method ->
                method.name == "call" &&
                    !method.isBridge &&
                    !method.isSynthetic &&
                    method.returnType == Bundle::class.java &&
                    method.parameterTypes.any { type -> type == String::class.java }
            }
            .distinctBy { method -> method.parameterTypes.toList() }

    private fun hiddenSettingName(args: Array<Any?>): String? {
        for (index in args.indices) {
            val value = args[index] as? String ?: continue
            if (value !in GET_METHODS) continue
            val key = args.getOrNull(index + 1) as? String ?: return null
            return key.takeIf { it in HIDDEN_SETTING_KEYS }
        }
        return null
    }

    private fun fakeDisabledBundle(): Bundle =
        Bundle().apply {
            putString(SETTINGS_VALUE_KEY, DISABLED_VALUE)
        }

    private fun logApplied(
        setting: String,
        uid: Int,
    ) {
        if (appliedLogged.compareAndSet(false, true)) {
            OEnhanceLog.i("隐藏开发者模式已生效：$setting -> $DISABLED_VALUE（调用方 uid $uid）")
        }
    }

    override fun restoreNativeState() {
        appliedLogged.set(false)
        OEnhanceLog.i("隐藏开发者模式已恢复系统原生设置值")
    }

    private companion object {
        const val CONTENT_PROVIDER_TRANSPORT_CLASS =
            "android.content.ContentProvider\$Transport"
        const val CONTENT_PROVIDER_NATIVE_CLASS =
            "android.content.ContentProviderNative"
        const val ON_TRANSACT_PARAMETER_COUNT = 4
        const val SETTINGS_VALUE_KEY = "value"
        const val DISABLED_VALUE = "0"
        const val APP_ID_MODULUS = 100000
        const val FIRST_APPLICATION_UID = 10000

        val HIDDEN_SETTING_KEYS =
            setOf(
                "development_settings_enabled",
                "adb_enabled",
                "adb_wifi_enabled",
            )

        val GET_METHODS = setOf("GET_global", "GET_secure", "GET_system")
    }
}
