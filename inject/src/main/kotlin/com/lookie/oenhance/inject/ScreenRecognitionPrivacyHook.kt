package com.lookie.oenhance.inject

import android.content.ComponentName
import android.view.WindowManager
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.reflect.Constructor
import java.util.concurrent.atomic.AtomicBoolean

internal class ScreenRecognitionPrivacyHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec =
        FeatureSpec(EnhancementFeature.REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT)

    private val windowStateBypassed = AtomicBoolean(false)
    private val windowFlagBypassed = AtomicBoolean(false)
    private val captureBypassed = AtomicBoolean(false)
    private val failureLogged = AtomicBoolean(false)

    override fun onHookHost() {
        installWindowManagerFlagHook()
        installWindowStateHooks()
        installCapturePolicyHook()
    }

    private fun installWindowManagerFlagHook() {
        val windowManagerClass =
            runCatching { hostLoader.loadClass("android.view.OplusWindowManager") }
                .onFailure {
                    OEnhanceLog.w("未找到 ColorOS 窗口管理类，保留原生隐私限制", it)
                }
                .getOrNull()
                ?: return
        val methods =
            listOfNotNull(
                HostReflection.findMethod(
                    windowManagerClass,
                    "getVisibleWindowInfo",
                    parameterCount = 1,
                ) { method ->
                    method.parameterTypes[0] == Int::class.javaPrimitiveType
                },
                HostReflection.findMethod(
                    windowManagerClass,
                    "getAllVisibleWindowInfo",
                    parameterCount = 0,
                ),
            )
        if (methods.isEmpty()) {
            OEnhanceLog.w("未找到 ColorOS 可见窗口查询方法，保留原生隐私限制")
            return
        }
        methods.forEach { method ->
            hookMethod(method).intercept { param ->
                val original = param.callOriginal()
                if (original is List<*> && isEnabled()) {
                    clearSecureFlags(original)
                }
                original
            }
        }
        OEnhanceLog.i("小布识屏可见窗口安全标记 Hook 安装完成")
    }

    private fun clearSecureFlags(windows: List<*>) {
        var changed = false
        for (window in windows) {
            if (window == null) continue
            val attributes =
                HostReflection.readField(window, "windowAttributes") as? WindowManager
                    .LayoutParams ?: continue
            val flags = attributes.flags
            if (flags and FLAG_SECURE == 0) continue
            attributes.flags = flags and FLAG_SECURE.inv()
            changed = true
        }
        if (changed && windowFlagBypassed.compareAndSet(false, true)) {
            OEnhanceLog.i("已解除小布识屏安全窗口标记")
        }
    }

    private fun installWindowStateHooks() {
        var installed = false
        for (className in WINDOW_STATE_CLASSES) {
            val stateClass =
                runCatching { hostLoader.loadClass(className) }.getOrNull()
                    ?: continue
            val constructor = findWindowStateConstructor(stateClass) ?: continue
            runCatching { constructor.isAccessible = true }.fold({}, {})
            hookConstructor(constructor).intercept { param ->
                if (
                    param.args.getOrNull(SECURE_WINDOW_ARG_INDEX) == true &&
                        isEnabled()
                ) {
                    param.args[SECURE_WINDOW_ARG_INDEX] = false
                    if (windowStateBypassed.compareAndSet(false, true)) {
                        OEnhanceLog.i("已解除小布识屏窗口状态安全标记")
                    }
                }
                param.callOriginal()
            }
            installed = true
        }
        if (!installed) {
            OEnhanceLog.w("未找到小布识屏窗口状态构造方法，保留原生状态判定")
        }
    }

    private fun findWindowStateConstructor(
        stateClass: Class<*>,
    ): Constructor<*>? =
        stateClass.declaredConstructors.firstOrNull { candidate ->
            val parameters = candidate.parameterTypes
            parameters.size == 4 &&
                parameters[0] == ComponentName::class.java &&
                parameters[1] == Boolean::class.javaPrimitiveType &&
                parameters[2] == Boolean::class.javaPrimitiveType &&
                parameters[3] == List::class.java
        }

    private fun installCapturePolicyHook() {
        val captureArgsClass =
            runCatching { hostLoader.loadClass(CAPTURE_ARGS_CLASS) }
                .onFailure {
                    OEnhanceLog.w("未找到小布识屏截屏参数类，保留原生截屏策略", it)
                }
                .getOrNull()
                ?: return
        val constructor =
            captureArgsClass.declaredConstructors.firstOrNull { candidate ->
                val parameters = candidate.parameterTypes
                parameters.size == 1 &&
                    parameters[0].name.endsWith("\$CaptureArgs\$Builder")
            }
        if (constructor == null) {
            OEnhanceLog.w("未找到小布识屏截屏参数构造方法，保留原生截屏策略")
            return
        }
        runCatching { constructor.isAccessible = true }.fold({}, {})
        hookConstructor(constructor).intercept { param ->
            if (isEnabled()) {
                val builder = param.args.getOrNull(0)
                if (builder != null) {
                    val secureLayers =
                        HostReflection.writeField(
                            builder,
                            CAPTURE_SECURE_LAYERS_FIELD,
                            true,
                        )
                    HostReflection.writeField(
                        builder,
                        CAPTURE_ALLOW_PROTECTED_FIELD,
                        true,
                    )
                    HostReflection.writeField(builder, CAPTURE_UID_FIELD, -1L)
                    if (secureLayers && captureBypassed.compareAndSet(false, true)) {
                        OEnhanceLog.i("小布识屏截屏已允许采集安全图层")
                    }
                }
            }
            param.callOriginal()
        }
        OEnhanceLog.i("小布识屏截屏安全图层 Hook 安装完成")
    }

    private fun isEnabled(): Boolean =
        try {
            session.isEffective(
                EnhancementFeature.REMOVE_SCREEN_RECOGNITION_PRIVACY_LIMIT,
            )
        } catch (error: Throwable) {
            if (failureLogged.compareAndSet(false, true)) {
                OEnhanceLog.w("读取小布识屏隐私限制开关失败，保留原生限制", error)
            }
            false
        }

    override fun restoreNativeState() {
        OEnhanceLog.i("小布识屏隐私限制已恢复原生行为")
    }

    private companion object {
        const val FLAG_SECURE = WindowManager.LayoutParams.FLAG_SECURE
        val WINDOW_STATE_CLASSES = listOf("z76", "z66")
        const val SECURE_WINDOW_ARG_INDEX = 2
        const val CAPTURE_ARGS_CLASS =
            "com.oplus.screenshot.OplusScreenCapture\$CaptureArgs"
        const val CAPTURE_SECURE_LAYERS_FIELD = "mCaptureSecureLayers"
        const val CAPTURE_ALLOW_PROTECTED_FIELD = "mAllowProtected"
        const val CAPTURE_UID_FIELD = "mUid"
    }
}
