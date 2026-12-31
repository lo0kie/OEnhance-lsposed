package com.lookie.oenhance.inject.feature.capture

import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.OPLUS_APP_PLATFORM_PACKAGE
import com.lookie.oenhance.contract.OPLUS_SCREENSHOT_PACKAGE
import com.lookie.oenhance.contract.OPLUS_SCREEN_RECORDER_PACKAGE
import com.lookie.oenhance.contract.SYSTEM_UI_PACKAGE
import com.lookie.oenhance.inject.FeatureSpec
import com.lookie.oenhance.inject.HostReflection
import com.lookie.oenhance.inject.OEnhanceHooker
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean

internal class ScreenCaptureClientHook(
    private val platform: CapturePlatformProfile =
        CapturePlatformProfile.current(),
) : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.ALLOW_SCREEN_CAPTURE)
    @Volatile private var settingsAllowScreenCapture: Boolean = false

    override fun onSettingsChanged(previous: com.lookie.oenhance.contract.EnhancementSettings?, current: com.lookie.oenhance.contract.EnhancementSettings) {
        settingsAllowScreenCapture = current.allowScreenCaptureEnabled
        if (!current.allowScreenCaptureEnabled) restoreStrippedWindowFlags()
    }

    private fun restoreStrippedWindowFlags() {
        val windows = synchronized(strippedWindows) { strippedWindows.toList().also { strippedWindows.clear() } }
        windows.forEach { window ->
            try {
                window.javaClass.getMethod("addFlags", Int::class.javaPrimitiveType)
                    .invoke(window, FLAG_SECURE)
            } catch (_: Throwable) {
            }
        }
    }

    private fun captureAllowed(): Boolean = settingsAllowScreenCapture && session.isAllowScreenCaptureEnabled()
    private val strippedWindows =
        java.util.Collections.synchronizedSet(
            java.util.Collections.newSetFromMap(java.util.WeakHashMap<Any, Boolean>()),
        )
    private val applied = AtomicBoolean(false)
    private val failures = AtomicBoolean(false)

    override fun onHookHost() {
        val loader = hostLoader
        when (packageName) {
            OPLUS_SCREENSHOT_PACKAGE -> {
                installOplusCaptureHooks(loader)
                installHardwareBufferHooks(loader)
                installCaptureArgsHooks(loader)
            }

            OPLUS_APP_PLATFORM_PACKAGE -> {
                installHardwareBufferHooks(loader)
                installCaptureArgsHooks(loader)
            }

            OPLUS_SCREEN_RECORDER_PACKAGE -> {
                installHardwareBufferHooks(loader)
                installScreenRecorderMonitorHook(loader)
            }

            SYSTEM_UI_PACKAGE -> {
                if (platform.isAndroid13) {
                    installCaptureArgsHooks(loader)
                }
            }

            else -> installGenericApplicationHooks(loader)
        }
    }

    override fun restoreNativeState() {
        OEnhanceLog.i("当前应用已注销截屏录屏 Hook 并恢复原生限制")
    }

    private fun installGenericApplicationHooks(loader: ClassLoader) {
        loadOptionalClass(loader, "android.view.Window")?.let { type ->
            type.declaredMethods
                .filter { method ->
                    method.name == "addFlags" &&
                        method.parameterCount == 1 &&
                        method.parameterTypes[0] == Int::class.javaPrimitiveType
                }
                .forEach { method ->
                    install("Window.addFlags", method) { param ->
                        if (captureAllowed()) {
                            val flags = param.args.getOrNull(0) as? Int
                            if (flags != null) {
                                if (flags and FLAG_SECURE != 0) strippedWindows.add(param.instance)
                                param.args[0] = flags and FLAG_SECURE.inv()
                            }
                        }
                        param.callOriginal()
                    }
                }
            type.declaredMethods
                .filter { method ->
                    method.name == "setFlags" &&
                        method.parameterCount == 2 &&
                        method.parameterTypes[0] == Int::class.javaPrimitiveType &&
                        method.parameterTypes[1] == Int::class.javaPrimitiveType
                }
                .forEach { method ->
                    install("Window.setFlags", method) { param ->
                        if (captureAllowed()) {
                            val flags = param.args.getOrNull(0) as? Int
                            val mask = param.args.getOrNull(1) as? Int
                            if (flags != null && mask != null && mask and FLAG_SECURE != 0) {
                                strippedWindows.add(param.instance)
                                param.args[0] =
                                    flags and FLAG_SECURE.inv()
                                param.args[1] = mask or FLAG_SECURE
                            }
                        }
                        param.callOriginal()
                    }
                }
        }

        loadOptionalClass(loader, "android.view.SurfaceControl\$Builder")?.let { type ->
            val method =
                HostReflection.findMethod(
                    type,
                    "setSecure",
                    parameterCount = 1,
                ) { candidate ->
                    candidate.parameterTypes[0] == Boolean::class.javaPrimitiveType
                }
            if (method != null) {
                install("SurfaceControl.Builder.setSecure", method) { param ->
                    if (captureAllowed()) {
                        param.args[0] = false
                    }
                    param.callOriginal()
                }
            }
        }

        loadOptionalClass(loader, "android.view.SurfaceControl\$Transaction")?.let { type ->
            type.declaredMethods
                .filter { method ->
                    method.name == "setSecure" &&
                        method.parameterCount == 2 &&
                        method.parameterTypes[1] == Boolean::class.javaPrimitiveType
                }
                .forEach { method ->
                    install("SurfaceControl.Transaction.setSecure", method) { param ->
                        if (captureAllowed()) {
                            param.args[1] = false
                        }
                        param.callOriginal()
                    }
                }
            type.declaredMethods
                .filter { method ->
                    method.name == "setSkipScreenshot" &&
                        method.parameterCount == 2 &&
                        method.parameterTypes[1] == Boolean::class.javaPrimitiveType
                }
                .forEach { method ->
                    install(
                        "SurfaceControl.Transaction.setSkipScreenshot",
                        method,
                    ) { param ->
                        if (captureAllowed()) {
                            param.args[1] = false
                        }
                        param.callOriginal()
                    }
                }
        }

        loadOptionalClass(loader, "android.view.SurfaceView")?.let { type ->
            val method =
                HostReflection.findMethod(
                    type,
                    "setSecure",
                    parameterCount = 1,
                ) { candidate ->
                    candidate.parameterTypes[0] == Boolean::class.javaPrimitiveType
                }
            if (method != null) {
                install("SurfaceView.setSecure", method) { param ->
                    if (captureAllowed()) {
                        param.args[0] = false
                    }
                    param.callOriginal()
                }
            }
        }

        loadOptionalClass(loader, "android.app.Activity")?.let { type ->
            val method =
                HostReflection.findMethod(
                    type,
                    "setRecentsScreenshotEnabled",
                    parameterCount = 1,
                ) { candidate ->
                    candidate.parameterTypes[0] == Boolean::class.javaPrimitiveType
                }
            if (method != null) {
                install("Activity.setRecentsScreenshotEnabled", method) { param ->
                    if (captureAllowed()) {
                        param.args[0] = true
                    }
                    param.callOriginal()
                }
            }
        }
    }

    private fun installOplusCaptureHooks(loader: ClassLoader) {
        loadOptionalClass(
            loader,
            "com.oplus.screenshot.OplusScreenCapture\$CaptureArgs\$Builder",
        )?.let { type ->
            val method =
                HostReflection.findMethod(
                    type,
                    "setUid",
                    parameterCount = 1,
                ) { candidate ->
                    candidate.parameterTypes[0] == Long::class.javaPrimitiveType
                }
            if (method != null) {
                install("OplusScreenCapture.Builder.setUid", method) { param ->
                    if (captureAllowed()) {
                        param.args[0] = -1L
                    }
                    param.callOriginal()
                }
            }
        }
    }

    private fun installHardwareBufferHooks(loader: ClassLoader) {
        listOfNotNull(
            loadOptionalClass(
                loader,
                "com.oplus.screenshot.OplusScreenCapture\$ScreenshotHardwareBuffer",
            ),
            loadOptionalClass(
                loader,
                "android.window.ScreenCapture\$ScreenshotHardwareBuffer",
            ),
            loadOptionalClass(
                loader,
                "android.view.SurfaceControl\$ScreenshotHardwareBuffer",
            ),
        ).forEach { type ->
            val method =
                HostReflection.findMethod(
                    type,
                    "containsSecureLayers",
                    parameterCount = 0,
                ) { candidate ->
                    candidate.returnType == Boolean::class.javaPrimitiveType
                }
            if (method != null) {
                install("${type.simpleName}.containsSecureLayers", method) { param ->
                    if (!captureAllowed()) {
                        param.callOriginal()
                    } else {
                        logApplied("containsSecureLayers")
                        false
                    }
                }
            }
        }
    }

    private fun installCaptureArgsHooks(loader: ClassLoader) {
        val className = platform.captureArgsClass
        val type = loadOptionalClass(loader, className) ?: return
        type.declaredMethods
            .filter { method ->
                method.name == "nativeCaptureDisplay" ||
                    method.name == "nativeCaptureLayers"
            }
            .forEach { method ->
                install("$className.${method.name}", method) { param ->
                    if (captureAllowed()) {
                        param.args.firstOrNull()?.let(::applyCapturePolicy)
                    }
                    param.callOriginal()
                }
            }
    }

    private fun installScreenRecorderMonitorHook(loader: ClassLoader) {
        loadOptionalClass(loader, "com.oplus.display.OplusInfoMonitor")?.let { type ->
            type.declaredMethods
                .filter { method ->
                    method.name == "registerSfEvent" &&
                        method.parameterCount >= 3
                }
                .forEach { method ->
                    install("OplusInfoMonitor.registerSfEvent", method) { param ->
                        val tag = param.args.getOrNull(2) as? String
                        val listenerName =
                            param.args.getOrNull(0)?.javaClass?.name
                        if (
                            captureAllowed() &&
                                tag == "com.oplus.screenrecordersecure" &&
                                listenerName?.startsWith(
                                    "com.oplus.screenrecorder.",
                                ) == true
                        ) {
                            logApplied("OplusInfoMonitor.registerSfEvent")
                            null
                        } else {
                            param.callOriginal()
                        }
                    }
                }
        }
    }

    private fun install(
        label: String,
        method: Method,
        interceptor: (com.highcapable.yukihookapi.hook.param.HookParam) -> Any?,
    ) {
        runCatching {
                hookMethod(method).intercept(interceptor)
                OEnhanceLog.i("应用截屏录屏 Hook 已安装：$packageName/$label")
            }
            .onFailure { error ->
                logFailure(label, error)
            }
    }

    private fun applyCapturePolicy(captureArgs: Any) {
        if (
            HostReflection.writeField(
                captureArgs,
                "mSecureContentPolicy",
                CAPTURE_POLICY,
            )
        ) {
            logApplied("mSecureContentPolicy")
            return
        }
        if (HostReflection.writeField(captureArgs, "mCaptureSecureLayers", true)) {
            logApplied("mCaptureSecureLayers")
        }
    }

    private fun logApplied(entry: String) {
        if (applied.compareAndSet(false, true)) {
            OEnhanceLog.i("应用截屏录屏限制已解除：package=$packageName, entry=$entry")
        }
    }

    private fun logFailure(
        label: String,
        error: Throwable,
    ) {
        reportInstallFailure(label, error)
        if (failures.compareAndSet(false, true)) {
            OEnhanceLog.w(
                "应用截屏录屏 Hook 失败并保持原生行为：package=$packageName, entry=$label",
                error,
            )
        }
    }

    private fun loadOptionalClass(
        loader: ClassLoader,
        className: String,
    ): Class<*>? =
        runCatching { loader.loadClass(className) }
            .onFailure {
                OEnhanceLog.d { "当前应用不存在截屏录屏目标类：$className" }
            }
            .getOrNull()

    private companion object {
        const val FLAG_SECURE = 0x00002000
        const val CAPTURE_POLICY = 1
    }
}
