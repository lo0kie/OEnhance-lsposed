package com.lookie.oenhance.inject.feature.capture

import android.hardware.display.DisplayManager
import android.os.Process
import android.os.SystemClock
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.OPLUS_APP_PLATFORM_PACKAGE
import com.lookie.oenhance.contract.OPLUS_SCREEN_RECORDER_PACKAGE
import com.lookie.oenhance.contract.OPLUS_SCREENSHOT_PACKAGE
import com.lookie.oenhance.contract.SYSTEM_UI_PACKAGE
import com.lookie.oenhance.inject.HostReflection
import com.lookie.oenhance.inject.HookRuntime
import com.lookie.oenhance.inject.OEnhanceHooker
import java.lang.reflect.Method
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import com.lookie.oenhance.inject.FeatureSpec

internal class ScreenCaptureSystemServerHook(
    private val platform: CapturePlatformProfile =
        CapturePlatformProfile.current(),
) : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.ALLOW_SCREEN_CAPTURE)
    @Volatile private var settingsAllowScreenCapture: Boolean = false

    override fun onSettingsChanged(previous: com.lookie.oenhance.contract.EnhancementSettings?, current: com.lookie.oenhance.contract.EnhancementSettings) {
        settingsAllowScreenCapture = current.allowScreenCaptureEnabled
    }

    private fun captureAllowed(): Boolean = settingsAllowScreenCapture && session.isAllowScreenCaptureEnabled()
    private val applied = AtomicBoolean(false)
    private val failures = AtomicBoolean(false)

    override fun onHookHost() {
        val loader = hostLoader
        deoptimizeSecurityCallers(loader)
        installWindowStateHook(loader)
        installCaptureMonitoringHooks(loader)
        installHardwareBufferHooks(loader)
        installCaptureArgsHooks(loader)
        installSecureContentPolicyHooks(loader)
        installSkipScreenshotHook(loader)
        installVirtualDisplayHooks(loader)
        installLegacyPermissionHook(loader)
    }

    override fun restoreNativeState() {
        OEnhanceLog.i("系统框架已注销截屏录屏 Hook 并恢复原生限制")
    }

    private fun deoptimizeSecurityCallers(loader: ClassLoader) {
        val classMethods =
            mapOf(
                "com.android.server.wm.WindowStateAnimator" to
                    setOf("createSurfaceLocked"),
                "com.android.server.wm.WindowManagerService" to
                    setOf("relayoutWindow"),
            )
        var count = 0
        classMethods.forEach { (className, names) ->
            val type = loadOptionalClass(loader, className) ?: return@forEach
            type.declaredMethods
                .filter { method -> method.name in names }
                .forEach { method ->
                    if (HookRuntime.deoptimize(method)) count += 1
                }
        }
        for (index in 0 until LAMBDA_SCAN_LIMIT) {
            val candidates =
                listOf(
                    "com.android.server.wm.RootWindowContainer\$\$ExternalSyntheticLambda$index" to
                        "accept",
                    "com.android.server.wm.DisplayContent\$$index" to "test",
                )
            candidates.forEach { (className, methodName) ->
                val type =
                    loadOptionalClass(
                        loader,
                        className,
                        logMissing = false,
                    ) ?: return@forEach
                type.declaredMethods
                    .filter { method -> method.name == methodName }
                    .forEach { method ->
                        if (HookRuntime.deoptimize(method)) count += 1
                    }
            }
        }
        if (count > 0) {
            OEnhanceLog.i("截屏录屏调用方已反优化：$count 个方法")
        }
    }

    private fun installWindowStateHook(loader: ClassLoader) {
        val type =
            loadOptionalClass(loader, "com.android.server.wm.WindowState")
                ?: return
        val method =
            HostReflection.findMethod(
                type,
                "isSecureLocked",
                parameterCount = 0,
            ) { candidate ->
                candidate.returnType == Boolean::class.javaPrimitiveType
            }
        if (method == null) {
            OEnhanceLog.w("未找到 WindowState.isSecureLocked")
            return
        }
        install(
            "WindowState.isSecureLocked",
            method,
        ) { param ->
            if (!captureAllowed()) {
                param.callOriginal()
            } else {
                logApplied("WindowState.isSecureLocked")
                false
            }
        }
    }

    private fun installCaptureMonitoringHooks(loader: ClassLoader) {
        loadOptionalClass(
            loader,
            "com.android.server.wm.ActivityTaskManagerService",
        )?.let { type ->
            val methods =
                type.declaredMethods.filter { method ->
                    method.name == "registerScreenCaptureObserver" &&
                        method.parameterCount == 2
                }
            methods.forEach { method ->
                install(
                    "ActivityTaskManagerService.registerScreenCaptureObserver",
                    method,
                ) { param ->
                    if (!captureAllowed()) {
                        param.callOriginal()
                    } else {
                        logApplied("registerScreenCaptureObserver")
                        null
                    }
                }
            }
        }

        loadOptionalClass(
            loader,
            "com.android.server.wm.WindowManagerService",
        )?.let { type ->
            val methods =
                type.declaredMethods.filter { method ->
                    method.name == "registerScreenRecordingCallback" &&
                        method.parameterCount == 1 &&
                        method.returnType == Boolean::class.javaPrimitiveType
                }
            methods.forEach { method ->
                install(
                    "WindowManagerService.registerScreenRecordingCallback",
                    method,
                ) { param ->
                    if (!captureAllowed()) {
                        param.callOriginal()
                    } else {
                        logApplied("registerScreenRecordingCallback")
                        false
                    }
                }
            }
        }
    }

    private fun installHardwareBufferHooks(loader: ClassLoader) {
        val hardwareBufferTypes =
            listOfNotNull(
                loadOptionalClass(
                    loader,
                    "android.window.ScreenCapture\$ScreenshotHardwareBuffer",
                ),
                loadOptionalClass(
                    loader,
                    "android.view.SurfaceControl\$ScreenshotHardwareBuffer",
                ),
            )
        hardwareBufferTypes.forEach { type ->
            val method =
                HostReflection.findMethod(
                    type,
                    "containsSecureLayers",
                    parameterCount = 0,
                ) { candidate ->
                    candidate.returnType == Boolean::class.javaPrimitiveType
                } ?: return@forEach
            install(
                "${type.simpleName}.containsSecureLayers",
                method,
            ) { param ->
                if (!captureAllowed()) {
                    param.callOriginal()
                } else {
                    logApplied("containsSecureLayers")
                    false
                }
            }
        }

        loadOptionalClass(
            loader,
            "com.android.server.wm.OplusLongshotMainWindow",
        )?.let { type ->
            type.declaredMethods
                .filter { method ->
                    method.name == "hasSecure" &&
                        method.returnType == Boolean::class.javaPrimitiveType
                }
                .forEach { method ->
                    install(
                        "OplusLongshotMainWindow.hasSecure",
                        method,
                    ) { param ->
                        if (!captureAllowed()) {
                            param.callOriginal()
                        } else {
                            logApplied("OplusLongshotMainWindow.hasSecure")
                            false
                        }
                    }
                }
        }
    }

    private fun installCaptureArgsHooks(loader: ClassLoader) {
        val className = platform.captureArgsClass
        val type = loadOptionalClass(loader, className) ?: return
        val methods =
            type.declaredMethods.filter { method ->
                method.name == "nativeCaptureDisplay" ||
                    method.name == "nativeCaptureLayers"
            }
        methods.forEach { method ->
            install("$className.${method.name}", method) { param ->
                if (captureAllowed()) {
                    param.args.firstOrNull()?.let { captureArgs ->
                        applyCapturePolicy(captureArgs)
                    }
                }
                param.callOriginal()
            }
        }
    }

    private fun installSecureContentPolicyHooks(loader: ClassLoader) {
        platform.secureContentPolicyClassNames.forEach { className ->
            val type = loadOptionalClass(loader, className) ?: return@forEach
            val method =
                HostReflection.findMethod(
                    type,
                    "setSecureContentPolicy",
                    parameterCount = 1,
                ) { candidate ->
                    candidate.parameterTypes[0] == Int::class.javaPrimitiveType
                } ?: return@forEach
            install("$className.setSecureContentPolicy", method) { param ->
                if (captureAllowed() && (param.args.getOrNull(0) as? Int) != CAPTURE_POLICY) {
                    param.args[0] = CAPTURE_POLICY
                    logApplied("setSecureContentPolicy")
                }
                param.callOriginal()
            }
        }
    }

    private fun installSkipScreenshotHook(loader: ClassLoader) {
        val type =
            loadOptionalClass(loader, "android.view.SurfaceControl\$Transaction")
                ?: return
        type.declaredMethods
            .filter { method ->
                method.name == "setSkipScreenshot" &&
                    method.parameterCount == 2 &&
                    method.parameterTypes[1] == Boolean::class.javaPrimitiveType
            }
            .forEach { method ->
                install(
                    "SurfaceControl.Transaction.setSkipScreenshot(server)",
                    method,
                ) { param ->
                    if (captureAllowed()) {
                        param.args[1] = false
                    }
                    param.callOriginal()
                }
            }
    }

    private fun installVirtualDisplayHooks(loader: ClassLoader) {
        val displayControllerClass =
            if (platform.usesDisplayControl) {
                "com.android.server.display.DisplayControl"
            } else {
                "android.view.SurfaceControl"
            }
        val displayControllerLabel =
            displayControllerClass.substringAfterLast('.')
        val displayControl =
            loadOptionalClass(
                loader,
                displayControllerClass,
            )
        displayControl?.let { type ->
            val methodName = platform.virtualDisplayMethodName
            type.declaredMethods
                .filter { method ->
                    method.name == methodName &&
                        method.parameterCount >= 2 &&
                        method.parameterTypes[0] == String::class.java &&
                        method.parameterTypes[1] == Boolean::class.javaPrimitiveType &&
                        (
                            method.parameterCount == 2 ||
                                platform.isAndroid17OrNewer
                        )
                }
                .forEach { method ->
                    install("$displayControllerLabel.$methodName", method) { param ->
                        val uniqueId = param.args.getOrNull(0) as? String
                        if (
                            captureAllowed() &&
                                !isCastDisplay(uniqueId, null) &&
                                !secureDisplayDisabledByProperty() &&
                                !isLegacyInternalVirtualDisplayCaller(
                                    loader,
                                    type.classLoader,
                                )
                        ) {
                            param.args[1] = true
                            logApplied("$displayControllerLabel.$methodName")
                        }
                        param.callOriginal()
                    }
                }
        }

        val adapterClassNames =
            buildList {
                add("com.android.server.display.VirtualDisplayAdapter")
                if (platform.isAndroid17OrNewer) {
                    add("com.android.server.display.DisplayManagerService")
                }
            }
        adapterClassNames.forEach { className ->
            val type = loadOptionalClass(loader, className) ?: return@forEach
            type.declaredMethods
                .filter { method ->
                    method.name == "createVirtualDisplayLocked"
                }
                .mapNotNull { method ->
                    val layout = VirtualDisplayLayout.from(method.parameterTypes)
                        ?: return@mapNotNull null
                    method to layout
                }
                .forEach { (method, layout) ->
                    install(
                        "$className.createVirtualDisplayLocked",
                        method,
                    ) { param ->
                        if (captureAllowed()) {
                            applySecureVirtualDisplayFlag(param.args, layout)
                        }
                        param.callOriginal()
                    }
                }
        }
    }

    private fun isLegacyInternalVirtualDisplayCaller(
        loader: ClassLoader,
        controllerLoader: ClassLoader?,
    ): Boolean {
        if (!platform.isAndroid13) return false
        return Thread.currentThread().stackTrace.any { frame ->
            if (frame.methodName != "createVirtualDisplayLocked") {
                return@any false
            }
            if (
                frame.className ==
                    "com.android.server.display.VirtualDisplayAdapter" ||
                    frame.className ==
                    "com.android.server.display.DisplayManagerService"
            ) {
                return@any true
            }
            runCatching {
                    loader.loadClass(frame.className).classLoader ==
                        controllerLoader
                }
                .getOrDefault(false)
        }
    }

    private fun secureDisplayDisabledByProperty(): Boolean =
        runCatching {
                val systemProperties =
                    Class.forName("android.os.SystemProperties")
                val get =
                    systemProperties.getMethod(
                        "get",
                        String::class.java,
                        String::class.java,
                    )
                (
                    get.invoke(
                        null,
                        PROP_DISABLE_SECURE_DISPLAY,
                        "",
                    ) as? String
                    ) == "1"
            }
            .getOrDefault(false)

    private fun installLegacyPermissionHook(loader: ClassLoader) {
        if (!platform.isAndroid13) return
        val type =
            loadOptionalClass(loader, "com.android.server.am.ActivityManagerService")
                ?: return
        val method =
            HostReflection.findMethod(
                type,
                "checkPermission",
                parameterCount = 3,
            ) { candidate ->
                candidate.parameterTypes[0] == String::class.java &&
                    candidate.parameterTypes[1] == Int::class.javaPrimitiveType &&
                    candidate.parameterTypes[2] == Int::class.javaPrimitiveType
            } ?: return
        install("ActivityManagerService.checkPermission", method) { param ->
            if (
                captureAllowed() &&
                    param.args.getOrNull(0) == "android.permission.CAPTURE_BLACKOUT_CONTENT"
            ) {
                param.args[0] = "android.permission.READ_FRAME_BUFFER"
                logApplied("CAPTURE_BLACKOUT_CONTENT")
            }
            param.callOriginal()
        }
    }

    private fun install(
        label: String,
        method: Method,
        interceptor: (com.highcapable.yukihookapi.hook.param.HookParam) -> Any?,
    ) {
        runCatching {
                hookMethod(method).intercept(interceptor)
                OEnhanceLog.i("截屏录屏 Hook 已安装：$label")
            }
            .onFailure { error ->
                logFailure(label, error)
            }
    }

    private fun applyCapturePolicy(captureArgs: Any) {
        val newPolicy =
            HostReflection.writeField(
                captureArgs,
                "mSecureContentPolicy",
                CAPTURE_POLICY,
            )
        if (newPolicy) {
            logApplied("ScreenCapture.mSecureContentPolicy")
            return
        }
        if (HostReflection.writeField(captureArgs, "mCaptureSecureLayers", true)) {
            logApplied("ScreenCapture.mCaptureSecureLayers")
        }
    }

    private fun applySecureVirtualDisplayFlag(
        args: Array<Any?>,
        layout: VirtualDisplayLayout,
    ) {
        if (secureDisplayDisabledByProperty()) return
        val uid = args.getOrNull(layout.uid) as? Int ?: Process.SYSTEM_UID
        val projection = args.getOrNull(layout.projection)
        if (uid >= Process.FIRST_APPLICATION_UID && projection == null) {
            return
        }
        val packageName = args.getOrNull(layout.packageName) as? String
        val displayName = args.getOrNull(layout.displayName) as? String
        if (isCastDisplay(packageName, displayName)) return
        val flags = args.getOrNull(layout.flags) as? Int ?: return
        if (flags and DisplayManager.VIRTUAL_DISPLAY_FLAG_SECURE != 0) return
        args[layout.flags] =
            flags or DisplayManager.VIRTUAL_DISPLAY_FLAG_SECURE
        logApplied("createVirtualDisplayLocked")
    }

    private fun isCastDisplay(
        packageName: String?,
        displayName: String?,
    ): Boolean {
        val normalizedPackage = packageName.orEmpty()
        if (
            normalizedPackage.isNotEmpty() &&
                (
                    normalizedPackage in CAST_PACKAGES ||
                        CAST_PACKAGE_PREFIXES.any { prefix ->
                            normalizedPackage.startsWith(prefix)
                        }
                )
        ) {
            return true
        }
        val normalizedName =
            displayName.orEmpty().lowercase(Locale.ROOT)
        return normalizedName.isNotEmpty() &&
            CAST_DISPLAY_NAME_HINTS.any { hint ->
                normalizedName.contains(hint)
            }
    }

    private fun logApplied(label: String) {
        if (applied.compareAndSet(false, true)) {
            OEnhanceLog.i("截屏录屏限制已解除：entry=$label")
        }
    }

    private fun logFailure(
        label: String,
        error: Throwable,
    ) {
        reportInstallFailure(label, error)
        if (failures.compareAndSet(false, true)) {
            OEnhanceLog.w("截屏录屏 Hook 失败并保持原生行为：$label", error)
        }
    }

    private fun loadOptionalClass(
        loader: ClassLoader,
        className: String,
        logMissing: Boolean = true,
    ): Class<*>? =
        runCatching { loader.loadClass(className) }
            .onFailure {
                if (logMissing) {
                    OEnhanceLog.d { "当前系统不存在截屏录屏目标类：$className" }
                }
            }
            .getOrNull()

    private class VirtualDisplayLayout(
        val projection: Int,
        val uid: Int,
        val packageName: Int,
        val displayName: Int,
        val flags: Int,
    ) {
        companion object {
            fun from(types: Array<Class<*>>): VirtualDisplayLayout? {
                val surfaceIndex =
                    types.indexOfFirst { type ->
                        type.name == "android.view.Surface"
                    }
                val flagsIndex =
                    surfaceIndex
                        .takeIf { it >= 0 && it + 1 < types.size }
                        ?.plus(1)
                        ?.takeIf { index ->
                            types[index] == Int::class.javaPrimitiveType
                        }
                        ?: return null
                val projectionIndex =
                    types.indexOfFirst { type ->
                        type.name ==
                            "android.media.projection.IMediaProjection"
                    }.let { index -> if (index >= 0) index else 1 }
                val uidIndex = projectionIndex + 1
                if (
                    uidIndex >= types.size ||
                        types[uidIndex] != Int::class.javaPrimitiveType ||
                        projectionIndex + 3 >= types.size
                ) {
                    return null
                }
                return VirtualDisplayLayout(
                    projection = projectionIndex,
                    uid = uidIndex,
                    packageName = projectionIndex + 2,
                    displayName = projectionIndex + 3,
                    flags = flagsIndex,
                )
            }
        }
    }

    private companion object {
        const val CAPTURE_POLICY = 1
        const val LAMBDA_SCAN_LIMIT = 20
        const val PROP_DISABLE_SECURE_DISPLAY =
            "persist.sys.screenshot.disable_secure_display"

        val CAST_PACKAGES =
            setOf(
                "com.oplus.cast",
                "com.oplus.linker",
                "com.oplus.ocar",
                "com.heytap.opluscarlink",
            )
        val CAST_PACKAGE_PREFIXES =
            listOf(
                "com.hpplay",
                "com.coloros.synergy",
                "com.oplus.synergy",
                "com.heytap.synergy",
            )
        val CAST_DISPLAY_NAME_HINTS =
            listOf(
                "cast",
                "synergy",
                "hpplay",
                "wifi-display",
                "wireless_display",
                "screenshare",
            )
    }
}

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
            } catch (_: Throwable) {}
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
