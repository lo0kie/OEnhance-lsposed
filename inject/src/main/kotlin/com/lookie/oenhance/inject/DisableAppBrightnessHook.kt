package com.lookie.oenhance.inject

import android.view.WindowManager
import com.lookie.oenhance.contract.AppSelectionKey
import com.lookie.oenhance.contract.AppSelectionMode
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean

internal class DisableAppBrightnessHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec =
        FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.DISABLE_APP_BRIGHTNESS)

    private val applied = AtomicBoolean(false)

    override fun onHookHost() {
        val sessionClass =
            runCatching {
                Class.forName("com.android.server.wm.Session", false, hostLoader)
            }.getOrNull()
        if (sessionClass == null) {
            OEnhanceLog.w("未找到 com.android.server.wm.Session，无法禁用应用调节亮度")
            return
        }
        var installed = 0
        sessionClass.declaredMethods.forEach { method ->
            try {
                val paramsIndex =
                    method.parameterTypes.indexOfFirst { type ->
                        type.name == "android.view.WindowManager\$LayoutParams"
                    }
                if (paramsIndex < 0 || !isWindowAttributesEntry(method)) return@forEach
                val methodName = method.name
                hookMethod(method).intercept { param ->
                    val attrs =
                        param.args.getOrNull(paramsIndex) as? WindowManager.LayoutParams
                    if (attrs != null && shouldBlock(param.instanceOrNull<Any>())) {
                        attrs.screenBrightness =
                            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                        logApplied("Session.$methodName")
                    }
                    param.callOriginal()
                }
                installed += 1
            } catch (error: Throwable) {
                OEnhanceLog.w("安装 Session 亮度 Hook 失败：${method.name}", error)
            }
        }
        if (installed == 0) {
            OEnhanceLog.w("未找到 Session 的 WindowManager.LayoutParams 入口，亮度 Hook 未安装")
        } else {
            OEnhanceLog.i("禁用应用调节亮度 Hook 已安装：$installed 个 Session 入口")
        }
    }

    private fun isWindowAttributesEntry(method: Method): Boolean =
        method.name in
            setOf(
                "addToDisplay",
                "addToDisplayAsUser",
                "relayout",
                "relayout2",
                "relayoutAsync",
                "relayoutAsync2",
            )

    private fun shouldBlock(sessionInstance: Any?): Boolean {
        if (sessionInstance == null) return false
        val packageName = readString(sessionInstance, "mPackageName")
        val uid =
            runCatching {
                val field = sessionInstance.javaClass.getDeclaredField("mUid")
                field.isAccessible = true
                field.getInt(sessionInstance)
            }.getOrNull()
        if (packageName == null && uid == null) return false
        val userId = uid?.div(100000)
        return when (session.snapshot().disableAppBrightnessSelectionMode) {
            AppSelectionMode.ALL_APPS -> true
            AppSelectionMode.SELECTED_APPS ->
                packageName != null &&
                    session.isAppSelected(
                        AppSelectionKey.DISABLE_APP_BRIGHTNESS,
                        packageName,
                        userId,
                    )
        }
    }

    private fun readString(instance: Any, name: String): String? =
        runCatching {
            val field = instance.javaClass.getDeclaredField(name)
            field.isAccessible = true
            field.get(instance) as? String
        }.getOrNull()

    private fun logApplied(entry: String) {
        if (applied.compareAndSet(false, true)) {
            OEnhanceLog.i("已禁用应用调节亮度：$entry")
        }
    }

    override fun restoreNativeState() {
        OEnhanceLog.i("应用亮度调节 Hook 已注销，恢复原生亮度行为")
    }
}
