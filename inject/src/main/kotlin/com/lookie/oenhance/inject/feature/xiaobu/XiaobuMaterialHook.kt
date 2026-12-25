package com.lookie.oenhance.inject.feature.xiaobu

import android.content.pm.ApplicationInfo
import android.inputmethodservice.InputMethodService
import android.os.SystemClock
import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.lookie.oenhance.contract.MODULE_PACKAGE
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.XIAOBU_KEYBOARD_PACKAGE
import com.lookie.oenhance.contract.XiaobuMaterialPolicy
import com.lookie.oenhance.inject.HostReflection
import com.lookie.oenhance.inject.OEnhanceHooker
import com.lookie.oenhance.inject.XiaobuMaterialSnapshot
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import java.lang.ref.WeakReference
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean
import com.lookie.oenhance.inject.FeatureSpec

internal class XiaobuMaterialHook(
    private val targets: XiaobuHostProfile = XiaobuHostProfiles.current,
) : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.XIAOBU_MATERIAL)
    private val config =
        CachedXiaobuConfig {
            session.xiaobuMaterialSnapshot()
        }
    private val liveValueHookInstalled = AtomicBoolean(false)
    private val materialApplied = AtomicBoolean(false)
    private val styleApplied = AtomicBoolean(false)
    private val cornerApplied = AtomicBoolean(false)
    private val failures = AtomicBoolean(false)

    @Volatile private var ime = WeakReference<InputMethodService>(null)
    @Volatile private var gateType: Class<*>? = null
    @Volatile private var liveStateField: Field? = null
    @Volatile private var lastSceneKey: SceneKey? = null
    @Volatile private var lastSceneRadius = -1

    private val activeStyle = ThreadLocal<StyleOverride?>()
    private val activeCornerRadius = ThreadLocal<Int?>()

    override fun onHookHost() {
        liveValueHookInstalled.set(false)
        materialApplied.set(false)
        styleApplied.set(false)
        cornerApplied.set(false)
        failures.set(false)
        lastSceneKey = null
        lastSceneRadius = -1
        activeStyle.remove()
        activeCornerRadius.remove()
        config.invalidate()
        val loader = hostLoader
        installInputMethodLifecycleHook()
        installAdmissionHooks(loader)
        installMaterialConditionHooks(loader)
        installStyleHooks(loader)
        installCornerHooks(loader)
        installLiveValueHookIfPossible()
    }

    override fun restoreNativeState() {
        config.invalidate()
        lastSceneKey = null
        lastSceneRadius = -1
        activeStyle.remove()
        activeCornerRadius.remove()
        materialApplied.set(false)
        styleApplied.set(false)
        cornerApplied.set(false)
        val service = ime.get()
        if (service != null) {
            refreshInputMethod(service)
        }
        OEnhanceLog.i("小布输入法已恢复系统原生材质、样式与圆角")
    }

    override fun onSettingsChanged(
        previous: com.lookie.oenhance.contract.EnhancementSettings?,
        current: com.lookie.oenhance.contract.EnhancementSettings,
    ) {
        if (previous == null || !current.xiaobuMaterialEnabled) return
        val changed =
            previous.xiaobuSmartCornersEnabled != current.xiaobuSmartCornersEnabled ||
                previous.xiaobuCustomStyleEnabled != current.xiaobuCustomStyleEnabled ||
                previous.xiaobuStyleOpacityPercent != current.xiaobuStyleOpacityPercent ||
                previous.xiaobuStyleBlurRadiusPx != current.xiaobuStyleBlurRadiusPx
        if (!changed) return
        config.invalidate()
        lastSceneKey = null
        lastSceneRadius = -1
        ime.get()?.let(::refreshInputMethod)
    }

    private fun refreshInputMethod(service: InputMethodService) {
        val refresh =
            Runnable {
                runCatching {
                        service.onConfigurationChanged(service.resources.configuration)
                        service.window?.window?.decorView?.let { decor ->
                            decor.requestLayout()
                            decor.invalidate()
                        }
                    }
                    .onFailure { error ->
                        logFailure("刷新小布输入法原生样式", error)
                    }
            }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            refresh.run()
        } else {
            Handler(Looper.getMainLooper()).post(refresh)
        }
    }

    private fun installInputMethodLifecycleHook() {
        val method =
            HostReflection.findMethod(
                InputMethodService::class.java,
                "onCreate",
                parameterCount = 0,
            ) ?: run {
                logFailure("InputMethodService.onCreate", null)
                return
            }
        install("InputMethodService.onCreate", method) { param ->
            val service = param.instanceOrNull<InputMethodService>()
            // libxposed 102 下 ORIGIN 调用框架虚方法会重新分派到宿主子类 onCreate，
            // 子类的 super.onCreate() 再次命中本 Hook 导致无限递归和 StackOverflowError；
            // callSpecial 直接非虚执行 InputMethodService.onCreate，打断递归。
            val result = param.callSpecial()
            if (service != null) {
                ime = WeakReference(service)
                installLiveValueHookIfPossible()
            }
            result
        }
    }

    private fun installAdmissionHooks(loader: ClassLoader) {
        val type = loadOptionalClass(loader, targets.gateClass) ?: return
        gateType = type
        liveStateField = HostReflection.findField(type, "a")

        val gate =
            HostReflection.findMethod(
                type,
                "b",
                parameterCount = 1,
            ) { method ->
                method.parameterTypes[0] == EditorInfo::class.java &&
                    method.returnType == Boolean::class.javaPrimitiveType
            }
        if (gate == null) {
            logFailure("${targets.gateClass}.b(EditorInfo)", null)
        } else {
            install("${targets.gateClass}.b(EditorInfo)", gate) { param ->
                val original = param.callOriginal()
                val editor = param.args.getOrNull(0) as? EditorInfo
                if (
                    config.value().enabled &&
                        !editor?.packageName.isNullOrBlank()
                ) {
                    logMaterialApplied("admission")
                    true
                } else {
                    original
                }
            }
        }

        val state =
            HostReflection.findMethod(
                type,
                "b",
                parameterCount = 0,
            ) { method ->
                method.returnType == Boolean::class.javaPrimitiveType
            }
        if (state != null) {
            install("${targets.gateClass}.b()", state) { param ->
                if (!config.value().enabled) {
                    param.callOriginal()
                } else {
                    logMaterialApplied("materialState")
                    true
                }
            }
        }
    }

    private fun installMaterialConditionHooks(loader: ClassLoader) {
        gateType?.let { type ->
            val theme =
                HostReflection.findMethod(
                    type,
                    "c",
                    parameterCount = 0,
                ) { method ->
                    method.returnType == Boolean::class.javaPrimitiveType
                }
            if (theme != null) {
                install("${targets.gateClass}.c()", theme) { param ->
                    if (!config.value().enabled) {
                        param.callOriginal()
                    } else {
                        logMaterialApplied("theme")
                        true
                    }
                }
            }
        }

        val sdkType =
            loadOptionalClass(loader, targets.sdkClass)
                ?: return
        val sdkVersionMethod = targets.sdkVersionMethod ?: return
        val sdkVersion =
            HostReflection.findMethod(
                sdkType,
                sdkVersionMethod,
                parameterCount = 0,
            ) { method ->
                method.returnType == Int::class.javaPrimitiveType
            }
        if (sdkVersion != null) {
            install("${targets.sdkClass}.$sdkVersionMethod()", sdkVersion) { param ->
                val override =
                    config.value().enabled && isMaterialCallStack()
                val result =
                    try {
                        param.callOriginal()
                    } catch (error: Throwable) {
                        if (override) {
                            logMaterialApplied("sdkVersion:error")
                            40
                        } else {
                            throw error
                        }
                    }
                if (!override) {
                    result
                } else {
                    val value = result as? Int
                    if (value == null) {
                        result
                    } else if (value < targets.materialMinSdkVersion) {
                        logMaterialApplied("sdkVersion")
                        targets.materialMinSdkVersion
                    } else {
                        value
                    }
                }
            }
        }
    }

    private fun installLiveValueHookIfPossible() {
        if (liveValueHookInstalled.get()) return
        val field = liveStateField ?: return
        val live =
            runCatching { field.get(null) }
                .onFailure { logFailure("读取宿主材质状态对象", it) }
                .getOrNull()
                ?: return
        val getValue =
            HostReflection.findMethod(
                live.javaClass,
                "getValue",
                parameterCount = 0,
            ) { method ->
                method.returnType == Boolean::class.javaPrimitiveType ||
                    method.returnType == Any::class.java
            } ?: return
        if (!liveValueHookInstalled.compareAndSet(false, true)) return
        install("${live.javaClass.name}.getValue", getValue) { param ->
            if (
                config.value().enabled &&
                    runCatching { field.get(null) }.getOrNull() ===
                    param.instanceOrNull<Any>()
            ) {
                logMaterialApplied("liveState")
                true
            } else {
                param.callOriginal()
            }
        }
    }

    private fun installStyleHooks(loader: ClassLoader) {
        val writerType =
            loadOptionalClass(loader, targets.styleWriterClass)
                ?: return
        val writer =
            HostReflection.findMethod(
                writerType,
                targets.styleWriterMethod,
                parameterCount = 0,
            ) { method ->
                method.returnType == Void.TYPE
            }
        if (writer == null) {
            logFailure("${targets.styleWriterClass}.${targets.styleWriterMethod}()", null)
        } else {
            install(
                "${targets.styleWriterClass}.${targets.styleWriterMethod}()",
                writer,
            ) { param ->
                val spec = currentStyleOverride()
                val previous = activeStyle.get()
                activeStyle.set(spec)
                try {
                    param.callOriginal()
                } finally {
                    restoreThreadLocal(activeStyle, previous)
                }
            }
        }

        loadOptionalClass(loader, targets.blurParamClass)?.let { type ->
            val method =
                HostReflection.findMethod(
                    type,
                    "setMaterialParams",
                    parameterCount = 3,
                ) { candidate ->
                    candidate.parameterTypes[0] == Int::class.javaPrimitiveType &&
                        candidate.parameterTypes[1] == FloatArray::class.java &&
                        candidate.parameterTypes[2] == FloatArray::class.java
                }
            if (method != null) {
                install("OplusBlurParam.setMaterialParams", method) { param ->
                    applyMaterialOpacity(param.args)
                    param.callOriginal()
                }
            }
        }

        loadOptionalClass(loader, targets.viewRootManagerClass)?.let { type ->
            val method =
                HostReflection.findMethod(
                    type,
                    "setBlurRadius",
                    parameterCount = 1,
                ) { candidate ->
                    candidate.parameterTypes[0] == Int::class.javaPrimitiveType
                }
            if (method != null) {
                install("ViewRootManager.setBlurRadius", method) { param ->
                    val spec = activeStyle.get()
                    val nativeRadius = param.args.getOrNull(0) as? Int
                    if (
                        spec != null &&
                            spec.blurRadiusPx >= 0 &&
                            nativeRadius != null &&
                            nativeRadius > 0
                    ) {
                        param.args[0] = spec.blurRadiusPx
                        logStyleApplied("blurRadius")
                    }
                    param.callOriginal()
                }
            }
        }
    }

    private fun applyMaterialOpacity(args: Array<Any?>) {
        val spec = activeStyle.get() ?: return
        if (spec.opacityPercent < 0) return
        if ((args.getOrNull(0) as? Int) != MATERIAL_TYPE_DEFAULT) return
        val original = args.getOrNull(2) as? FloatArray ?: return
        if (original.size != 4) return
        val adjusted =
            XiaobuMaterialPolicy.withOpacity(
                source = original,
                opacityPercent = spec.opacityPercent,
            )
        args[2] = adjusted
        logStyleApplied("materialTint")
    }

    private fun installCornerHooks(loader: ClassLoader) {
        loadOptionalClass(loader, targets.viewRootManagerClass)?.let { type ->
            val setter =
                HostReflection.findMethod(
                    type,
                    "setCornerRadius",
                    parameterCount = 4,
                ) { candidate ->
                    candidate.parameterTypes.all { parameter ->
                        parameter == Float::class.javaPrimitiveType
                    }
                }
            if (setter != null) {
                install("ViewRootManager.setCornerRadius", setter) { param ->
                    val radiusDp = activeCornerRadius.get()
                    if (radiusDp != null && radiusDp >= 0) {
                        applyMainKeyboardCorners(param.args, radiusDp)
                    }
                    param.callOriginal()
                }
            }
        }

        loadOptionalClass(loader, targets.outlineClass)?.let { type ->
            val constructor =
                type.declaredConstructors.firstOrNull { candidate ->
                    candidate.parameterCount == 6 &&
                        candidate.parameterTypes[0] == ViewGroup::class.java &&
                        candidate.parameterTypes[1] ==
                        Boolean::class.javaPrimitiveType &&
                        candidate.parameterTypes
                            .drop(2)
                            .all { parameter ->
                                parameter == Float::class.javaPrimitiveType
                            }
                }
            if (constructor == null) {
                logFailure("${targets.outlineClass}.<init>", null)
            } else {
                install("${targets.outlineClass}.<init>", constructor) { param ->
                    val radiusDp = activeCornerRadius.get()
                    if (radiusDp != null && radiusDp >= 0) {
                        applyOutlineCorners(param.args, radiusDp)
                    }
                    param.callOriginal()
                }
            }
        }

        val writerType =
            loadOptionalClass(loader, targets.cornerWriterClass)
                ?: return
        val writer =
            HostReflection.findMethod(
                writerType,
                targets.cornerWriterMethod,
                parameterCount = 0,
            ) { method ->
                method.returnType == Void.TYPE
            }
        if (writer == null) {
            logFailure("${targets.cornerWriterClass}.${targets.cornerWriterMethod}()", null)
            return
        }
        install(
            "${targets.cornerWriterClass}.${targets.cornerWriterMethod}()",
            writer,
        ) { param ->
            val editor =
                ime.get()?.currentInputEditorInfo
            val radius = smartCornerRadius(editor, config.value())
            val previous = activeCornerRadius.get()
            activeCornerRadius.set(radius)
            try {
                param.callOriginal()
            } finally {
                restoreThreadLocal(activeCornerRadius, previous)
            }
        }
    }

    private fun applyMainKeyboardCorners(
        args: Array<Any?>,
        radiusDp: Int,
    ) {
        val bottomLeft = args.getOrNull(2) as? Float ?: return
        val bottomRight = args.getOrNull(3) as? Float ?: return
        if (bottomLeft != 0f || bottomRight != 0f) return
        val topLeft = args.getOrNull(0) as? Float ?: return
        val topRight = args.getOrNull(1) as? Float ?: return
        val density =
            hostApplication
                ?.resources
                ?.displayMetrics
                ?.density
                ?: 1f
        val radiusPx = radiusDp * density
        args[0] = minOf(topLeft, radiusPx)
        args[1] = minOf(topRight, radiusPx)
        logCornerApplied("cornerRadius")
    }

    private fun applyOutlineCorners(
        args: Array<Any?>,
        radiusDp: Int,
    ) {
        val floating = args.getOrNull(1) as? Boolean ?: return
        val topLeft = args.getOrNull(2) as? Float ?: return
        val topRight = args.getOrNull(3) as? Float ?: return
        val bottomLeft = args.getOrNull(4) as? Float ?: return
        val bottomRight = args.getOrNull(5) as? Float ?: return
        if (floating || bottomLeft != 0f || bottomRight != 0f) return
        val density =
            hostApplication
                ?.resources
                ?.displayMetrics
                ?.density
                ?: 1f
        val radiusPx = radiusDp * density
        val appliedLeft = minOf(topLeft, radiusPx)
        val appliedRight = minOf(topRight, radiusPx)
        args[2] = appliedLeft
        args[3] = appliedRight
        if (appliedLeft != topLeft || appliedRight != topRight) {
            logCornerApplied("outline")
        }
    }

    private fun currentStyleOverride(): StyleOverride? {
        val settings = config.value()
        if (!settings.enabled || !settings.customStyleEnabled) {
            return null
        }
        val editor = ime.get()?.currentInputEditorInfo
        if (!styleTargetPackage(editor?.packageName)) return null
        if (
            settings.styleOpacityPercent < 0 &&
                settings.styleBlurRadiusPx < 0
        ) {
            return null
        }
        return StyleOverride(
            opacityPercent = settings.styleOpacityPercent,
            blurRadiusPx = settings.styleBlurRadiusPx,
        )
    }

    private fun smartCornerRadius(
        editor: EditorInfo?,
        settings: XiaobuMaterialSnapshot,
    ): Int {
        if (
            !settings.enabled ||
                editor == null ||
                !isAdaptiveCornerPackage(editor.packageName)
        ) {
            return -1
        }
        val hint = editor.hintText?.toString()
        val key =
            SceneKey(
                packageName = editor.packageName,
                inputType = editor.inputType,
                imeOptions = editor.imeOptions,
                hint = hint,
                smartCornersEnabled = settings.smartCornersEnabled,
            )
        if (key == lastSceneKey) return lastSceneRadius
        val thirdParty = isThirdPartyPackage(editor.packageName) ?: return -1
        val action = editor.imeOptions and EditorInfo.IME_MASK_ACTION
        var multiline =
            editor.inputType and InputType.TYPE_MASK_CLASS ==
                InputType.TYPE_CLASS_TEXT &&
                editor.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0
        if (
            multiline &&
                hint != null &&
                COMMENT_HINTS.any(hint::contains)
        ) {
            multiline = false
        }
        val radius =
            XiaobuMaterialPolicy.cornerRadiusDp(
                enabled = settings.enabled,
                smartCornersEnabled = settings.smartCornersEnabled,
                thirdPartyApp = thirdParty,
                previewApp = editor.packageName == MODULE_PACKAGE,
                searchAction = action == EditorInfo.IME_ACTION_SEARCH,
                sendAction = action == EditorInfo.IME_ACTION_SEND,
                multiline = multiline,
            )
        lastSceneKey = key
        lastSceneRadius = radius
        return radius
    }

    private fun isThirdPartyPackage(packageName: String): Boolean? =
        runCatching {
                val info =
                    hostApplication
                        ?.packageManager
                        ?.getApplicationInfo(packageName, 0)
                        ?: return@runCatching null
                info.flags and
                    (
                        ApplicationInfo.FLAG_SYSTEM or
                            ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
                    ) == 0
            }
            .onFailure { logFailure("读取输入应用信息", it) }
            .getOrNull()

    private fun isMaterialCallStack(): Boolean =
        Thread.currentThread().stackTrace.any { frame ->
            frame.className == targets.gateClass ||
                (
                    frame.className == targets.callerClass &&
                        frame.methodName == targets.callerMethod
                )
        }

    private fun install(
        label: String,
        method: Method,
        interceptor: (com.highcapable.yukihookapi.hook.param.HookParam) -> Any?,
    ) {
        runCatching {
                hookMethod(method).intercept(interceptor)
                OEnhanceLog.i("小布输入法 Hook 已安装：$label")
            }
            .onFailure { error ->
                logFailure(label, error)
            }
    }

    private fun install(
        label: String,
        constructor: java.lang.reflect.Constructor<*>,
        interceptor: (com.highcapable.yukihookapi.hook.param.HookParam) -> Any?,
    ) {
        runCatching {
                hookConstructor(constructor).intercept(interceptor)
                OEnhanceLog.i("小布输入法 Hook 已安装：$label")
            }
            .onFailure { error ->
                logFailure(label, error)
            }
    }

    private fun loadOptionalClass(
        loader: ClassLoader,
        className: String,
    ): Class<*>? =
        runCatching { loader.loadClass(className) }
            .onFailure { error ->
                logFailure("加载 $className", error)
            }
            .getOrNull()

    private fun logMaterialApplied(entry: String) {
        if (materialApplied.compareAndSet(false, true)) {
            OEnhanceLog.i("小布输入法通透材质已生效：entry=$entry")
        }
    }

    private fun logStyleApplied(entry: String) {
        if (styleApplied.compareAndSet(false, true)) {
            OEnhanceLog.i("小布输入法自定义样式已生效：entry=$entry")
        }
    }

    private fun logCornerApplied(entry: String) {
        if (cornerApplied.compareAndSet(false, true)) {
            OEnhanceLog.i("小布输入法智能圆角已生效：entry=$entry")
        }
    }

    private fun logFailure(
        label: String,
        error: Throwable?,
    ) {
        reportInstallFailure(label, error)
        if (!failures.compareAndSet(false, true)) return
        if (error == null) {
            OEnhanceLog.w("小布输入法接口缺失，保持原生行为：$label")
        } else {
            OEnhanceLog.w("小布输入法 Hook 失败，保持原生行为：$label", error)
        }
    }

    private fun styleTargetPackage(packageName: String?): Boolean =
        !packageName.isNullOrBlank() &&
            packageName != XIAOBU_KEYBOARD_PACKAGE

    private fun isAdaptiveCornerPackage(packageName: String): Boolean =
        packageName.isNotBlank() &&
            packageName != "android" &&
            packageName != XIAOBU_KEYBOARD_PACKAGE &&
            packageName != "com.android.mms"

    private fun <T> restoreThreadLocal(
        local: ThreadLocal<T>,
        previous: T?,
    ) {
        if (previous == null) {
            local.remove()
        } else {
            local.set(previous)
        }
    }

    private data class StyleOverride(
        val opacityPercent: Int,
        val blurRadiusPx: Int,
    )

    private data class SceneKey(
        val packageName: String?,
        val inputType: Int,
        val imeOptions: Int,
        val hint: String?,
        val smartCornersEnabled: Boolean,
    )

    private companion object {
        const val MATERIAL_TYPE_DEFAULT = 1
        val COMMENT_HINTS =
            listOf(
                "评论",
                "回复",
                "留下你的想法",
                "发送消息",
                "说点什么",
            )
    }

}

private class CachedXiaobuConfig(
    private val ttlMillis: Long = 250L,
    private val load: () -> XiaobuMaterialSnapshot,
) {
    @Volatile private var checkedAt = 0L
    @Volatile private var cached = XiaobuMaterialSnapshot()

    fun value(): XiaobuMaterialSnapshot {
        val now = SystemClock.elapsedRealtime()
        if (checkedAt != 0L && now - checkedAt < ttlMillis) {
            return cached
        }
        synchronized(this) {
            val current = SystemClock.elapsedRealtime()
            if (checkedAt != 0L && current - checkedAt < ttlMillis) {
                return cached
            }
            cached = runCatching(load).getOrDefault(XiaobuMaterialSnapshot())
            checkedAt = current
            return cached
        }
    }

    fun invalidate() {
        synchronized(this) {
            checkedAt = 0L
        }
    }
}
