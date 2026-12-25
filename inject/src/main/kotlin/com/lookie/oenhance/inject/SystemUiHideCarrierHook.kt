package com.lookie.oenhance.inject

import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.HideCarrierSurface
import com.lookie.oenhance.contract.OEnhanceLog
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicBoolean

private const val CUSTOMIZE_FEATURE_OPTION_CLASS =
    "com.oplusos.systemui.common.feature.CustomizeFeatureOption"
private const val APP_FEATURE_UTILS_CLASS =
    "com.oplus.coreapp.appfeature.AppFeatureProviderUtils"
private const val OPLUS_HOME_STATUS_BAR_VIEW_MODEL_CLASS =
    "com.oplus.systemui.statusbar.pipeline.shared.ui.viewmodel.OplusHomeStatusBarViewModelImpl"
private const val OPLUS_QUICK_STATUS_BAR_HEADER_CLASS =
    "com.oplus.systemui.qs.OplusQuickStatusBarHeader"
private const val SHADE_CARRIER_CLASS =
    "com.android.systemui.shade.carrier.ShadeCarrier"
private const val OPLUS_STAT_CARRIER_TEXT_CONTROLLER_CLASS =
    "com.oplus.systemui.statusbar.widget.OplusStatCarrierTextController"
private const val OPERATOR_NAME_TEXT_ID = 0x7f0a09cb
private const val OPERATOR_NAME_FRAME_ID = 0x7f0a09cc
private const val KEYGUARD_CARRIER_TEXT_ID = 0x7f0a06eb
private const val QS_CARRIER_TEXT_ID = 0x7f0a0b7b
private const val QS_FOOTER_CARRIER_TEXT_ID = 0x7f0a0bac
private const val SHADE_CARRIER_TEXT_ID = 0x7f0a0d4c

internal class SystemUiHideCarrierHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.HIDE_STATUS_BAR_CARRIER)
    private val feature = EnhancementFeature.HIDE_STATUS_BAR_CARRIER
    private val installedLogged = AtomicBoolean(false)
    private val originalFeatureOption = Collections.synchronizedMap(WeakHashMap<Class<*>, Boolean>())
    private val seenCarrierViews =
        Collections.synchronizedSet(
            Collections.newSetFromMap(WeakHashMap<View, Boolean>()),
        )
    private val originalVisibility = Collections.synchronizedMap(WeakHashMap<View, Int>())
    private val qsHeaders =
        Collections.synchronizedSet(
            Collections.newSetFromMap(WeakHashMap<View, Boolean>()),
        )
    private val originalQsContainerVisibility =
        Collections.synchronizedMap(WeakHashMap<View, Int>())
    private val statusViewModelOriginals =
        Collections.synchronizedMap(WeakHashMap<Any, Map<String, Any?>>())
    private val mainHandler by lazy(LazyThreadSafetyMode.NONE) {
        Handler(Looper.getMainLooper())
    }
    @Volatile private var currentSettings = EnhancementSettings()
    @Volatile private var disposed = false

    override fun onHookHost() {
        disposed = false
        currentSettings = session.snapshot()
        installFeatureOptionHooks()
        installStatusViewModelHooks()
        installQuickSettingsLayoutHooks()
        installLockScreenCarrierHooks()
        installViewHooks()
        installShadeCarrierHook()
        applyFeatureOption()
        applyStatusViewModels()
        if (installedLogged.compareAndSet(false, true)) {
            OEnhanceLog.i("状态栏运营商隐藏 Hook 安装完成")
        }
    }

    override fun onSettingsChanged(
        previous: EnhancementSettings?,
        current: EnhancementSettings,
    ) {
        currentSettings = current
        OEnhanceLog.i(
            "运营商隐藏位置更新：statusBar=${current.hideStatusBarCarrierEnabled}, " +
                "notificationCenter=${current.hideCarrierNotificationCenterEnabled}, " +
                "controlCenter=${current.hideCarrierControlCenterEnabled}, " +
                "lockscreen=${current.hideCarrierLockscreenEnabled}",
        )
        postOnMain {
            if (disposed) return@postOnMain
            applyFeatureOption()
            applyStatusViewModels()
            applyToTrackedViews()
            applyQuickSettingsHeaders()
        }
    }

    override fun restoreNativeState() {
        currentSettings = EnhancementSettings()
        postOnMain {
            restoreFeatureOption()
            applyStatusViewModels()
            restoreTrackedViews()
            restoreQuickSettingsHeaders()
            synchronized(qsHeaders) { qsHeaders.clear() }
        }
    }

    override fun onDispose() {
        disposed = true
        restoreNativeState()
    }

    private fun installFeatureOptionHooks() {
        val option = loadClass(CUSTOMIZE_FEATURE_OPTION_CLASS) ?: return
        val field =
            runCatching { option.getDeclaredField("sIsShowOperatorName") }
                .onFailure { OEnhanceLog.w("未找到 sIsShowOperatorName 字段", it) }
                .getOrNull() ?: return
        runCatching { field.isAccessible = true }
            .onFailure {
                OEnhanceLog.w("无法访问 sIsShowOperatorName 字段", it)
                return
            }
        originalFeatureOption[option] = runCatching { field.getBoolean(null) }.getOrDefault(true)
        val isFeatureSupport =
            loadClass(APP_FEATURE_UTILS_CLASS)
                ?.let { HostReflection.findMethod(it, "isFeatureSupport", parameterCount = 3) }
                ?: return
        hookMethod(isFeatureSupport).intercept { param ->
            val result = param.callOriginal()
            if (
                shouldHideStatusBar() &&
                    param.args.getOrNull(2) == "com.android.systemui.show_operator_name"
            ) {
                runCatching { field.setBoolean(null, false) }
                    .onFailure { OEnhanceLog.w("设置运营商原生特性开关失败", it) }
                return@intercept false
            }
            val featureValue = (result as? Boolean) ?: false
            runCatching { field.setBoolean(null, featureValue) }
                .onFailure { OEnhanceLog.w("恢复运营商原生特性开关失败", it) }
            result
        }
    }

    private fun installLockScreenCarrierHooks() {
        val controller = loadClass(OPLUS_STAT_CARRIER_TEXT_CONTROLLER_CLASS) ?: return
        controller.declaredMethods
            .filter { method ->
                when (method.name) {
                    "setVisible",
                    "updateCarrierInfo",
                    "access\$animateAppear",
                    "access\$animateDisappear",
                    -> method.parameterTypes.size == 1
                    "showCarrierInternal",
                    "hideCarrierInternal",
                    -> method.parameterTypes.isEmpty()
                    else -> false
                }
            }
            .forEach { method ->
                hookMethod(method).intercept { param ->
                    val result = param.callOriginal()
                    val instance =
                        param.instanceOrNull<Any>()
                            ?: param.args.getOrNull(0)?.takeIf(controller::isInstance)
                    if (instance != null) {
                        applyLockScreenControllerVisibility(
                            instance = instance,
                            refreshOriginalVisibility =
                                method.name != "updateCarrierInfo",
                        )
                    }
                    result
                }
            }
    }

    private fun applyLockScreenControllerVisibility(
        instance: Any,
        refreshOriginalVisibility: Boolean,
    ) {
        postOnMain {
            if (disposed) return@postOnMain
            val view = HostReflection.readField(instance, "mView") as? View ?: return@postOnMain
            seenCarrierViews.add(view)
            if (shouldHide(CarrierRegion.LOCKSCREEN)) {
                hideCarrier(
                    view = view,
                    refreshOriginalVisibility = refreshOriginalVisibility,
                )
            }
        }
    }

    private fun installViewHooks() {
        val settingText =
            HostReflection.findMethod(
                android.widget.TextView::class.java,
                "setText",
                parameterCount = 1,
            ) { it.parameterTypes[0] == CharSequence::class.java }
        hookMethod(settingText ?: return).intercept { param ->
            val result = param.callOriginal()
            val view = param.instanceOrNull<View>() ?: return@intercept result
            if (carrierRegion(view) != null) {
                applyCarrierVisibility(view)
            }
            result
        }
        val qsController = loadClass("com.oplus.systemui.qs.OplusQSCarrierTextController")
        qsController?.let(HookReflection::allMethods).orEmpty()
            .filter { it.name == "updateCarrierTextInBgThread" }
            .forEach { method ->
                hookMethod(method).intercept { param ->
                    if (shouldHide(HideCarrierSurface.CONTROL_CENTER)) {
                        hideCallbackTarget(param.instanceOrNull<Any>())
                        param.result = null
                        return@intercept null
                    }
                    param.callOriginal()
                }
            }
        val qsCallback =
            loadClass("com.oplus.systemui.qs.widget.OplusQSCarrierText\$1")
        qsCallback?.let(HookReflection::allMethods).orEmpty()
            .filter { it.name == "updateCarrierInfo" }
            .forEach { method ->
                hookMethod(method).intercept { param ->
                    if (shouldHide(HideCarrierSurface.CONTROL_CENTER)) {
                        hideCallbackTarget(param.instanceOrNull<Any>())
                        param.result = null
                        return@intercept null
                    }
                    param.callOriginal()
                }
            }
        val secondCarrierCallback =
            loadClass("com.oplus.systemui.qs.widget.OplusSecondCarrierText\$2")
        secondCarrierCallback?.let(HookReflection::allMethods).orEmpty()
            .filter { it.name == "updateCarrierInfo" || it.name == "setVisible" }
            .forEach { method ->
                hookMethod(method).intercept { param ->
                    if (shouldHide(HideCarrierSurface.CONTROL_CENTER)) {
                        if (method.name == "setVisible" && param.args.isNotEmpty()) {
                            param.args[0] = false
                        }
                        hideCallbackTarget(param.instanceOrNull<Any>())
                        param.result = null
                        return@intercept null
                    }
                    param.callOriginal()
                }
            }
    }

    private fun installShadeCarrierHook() {
        val shadeCarrier = loadClass(SHADE_CARRIER_CLASS) ?: return
        val carrierTextField =
            runCatching {
                shadeCarrier.getDeclaredField("mCarrierText")
                    .apply { isAccessible = true }
            }.getOrNull() ?: return
        val setCarrierText =
            HostReflection.findMethod(
                shadeCarrier,
                "setCarrierText",
                parameterCount = 1,
            ) ?: return
        hookMethod(setCarrierText).intercept { param ->
            val result = param.callOriginal()
            val instance = param.instanceOrNull<Any>() ?: return@intercept result
            val carrier = runCatching { carrierTextField.get(instance) as? View }.getOrNull()
            if (carrier != null) {
                applyCarrierVisibility(carrier, CarrierRegion.NOTIFICATION_CENTER)
            }
            result
        }
    }

    private fun hideCallbackTarget(instance: Any?) {
        if (instance == null) return
        val target =
            runCatching {
                instance.javaClass.getDeclaredField("this\$0")
                    .apply { isAccessible = true }
                    .get(instance)
            }.getOrNull()
        if (target is View) {
            applyCarrierVisibility(target, CarrierRegion.CONTROL_CENTER)
        }
    }

    private fun installQuickSettingsLayoutHooks() {
        val headerType = loadClass(OPLUS_QUICK_STATUS_BAR_HEADER_CLASS) ?: return
        headerType.declaredMethods
            .filter { it.name == "onFinishInflate" || it.name == "onConfigurationChanged" }
            .forEach { method ->
                hookMethod(method).intercept { param ->
                    val result = param.callOriginal()
                    val header = param.instanceOrNull<View>() ?: return@intercept result
                    registerQuickSettingsHeader(header)
                    result
                }
            }
        val minLeftWidth =
            HostReflection.findMethod(headerType, "getMinLeftWidth", parameterCount = 0)
        hookMethod(minLeftWidth ?: return).intercept { param ->
            val result = param.callOriginal()
            val header = param.instanceOrNull<View>()
            if (header != null && synchronized(qsHeaders) { !qsHeaders.contains(header) }) {
                registerQuickSettingsHeader(header)
            }
            if (shouldHide(HideCarrierSurface.CONTROL_CENTER)) 0 else result
        }
    }

    private fun registerQuickSettingsHeader(header: View) {
        qsHeaders.add(header)
        runCatching {
            header.javaClass.getDeclaredField("mQsCarrierText")
                .apply { isAccessible = true }
                .get(header) as? View
        }.getOrNull()?.let { carrier ->
            applyCarrierVisibility(carrier, CarrierRegion.CONTROL_CENTER)
        }
        val container =
            runCatching {
                header.javaClass.getDeclaredField("mQsClockContainer")
                    .apply { isAccessible = true }
                    .get(header) as? ViewGroup
            }.getOrNull() ?: return
        synchronized(originalQsContainerVisibility) {
            if (
                !originalQsContainerVisibility.containsKey(container) &&
                    container.visibility != View.GONE
            ) {
                originalQsContainerVisibility[container] = container.visibility
            }
        }
        applyQuickSettingsContainer(container)
    }

    private fun applyQuickSettingsHeaders() {
        synchronized(qsHeaders) { qsHeaders.toList() }.forEach { header ->
            val container =
                runCatching {
                    header.javaClass.getDeclaredField("mQsClockContainer")
                        .apply { isAccessible = true }
                        .get(header) as? ViewGroup
                }.getOrNull() ?: return@forEach
            applyQuickSettingsContainer(container)
        }
    }

    private fun applyQuickSettingsContainer(container: ViewGroup) {
        if (!shouldHide(HideCarrierSurface.CONTROL_CENTER)) {
            restoreQuickSettingsContainer(container)
            return
        }
        val hasNonCarrierChild =
            (0 until container.childCount).any { index ->
                val child = container.getChildAt(index)
                child.visibility != View.GONE && carrierRegion(child) == null
            }
        if (!hasNonCarrierChild && container.visibility != View.GONE) {
            container.visibility = View.GONE
        } else if (hasNonCarrierChild) {
            restoreQuickSettingsContainer(container)
        }
    }

    private fun restoreQuickSettingsContainer(container: ViewGroup) {
        val original =
            synchronized(originalQsContainerVisibility) {
                originalQsContainerVisibility[container]
            }
        if (original != null && container.visibility != original) {
            container.visibility = original
        }
    }

    private fun restoreQuickSettingsHeaders() {
        synchronized(originalQsContainerVisibility) {
            originalQsContainerVisibility.entries.toList()
        }.forEach { (container, visibility) ->
            if (container.visibility != visibility) {
                container.visibility = visibility
            }
        }
    }

    private fun installStatusViewModelHooks() {
        val viewModel = loadClass(OPLUS_HOME_STATUS_BAR_VIEW_MODEL_CLASS) ?: return
        val constructors =
            viewModel.declaredConstructors.filter { it.parameterTypes.isNotEmpty() }
        if (constructors.isEmpty()) return
        hookConstructor(constructors.first()).intercept { param ->
            val result = param.callOriginal()
            val instance = param.instanceOrNull<Any>() ?: return@intercept result
            rememberStatusViewModelOriginals(instance)
            applyStatusViewModel(instance)
            result
        }
    }

    private fun rememberStatusViewModelOriginals(instance: Any) {
        if (statusViewModelOriginals.containsKey(instance)) return
        val originals =
            linkedMapOf<String, Any?>().apply {
                STATUS_VIEW_MODEL_FIELDS.forEach { fieldName ->
                    runCatching {
                        instance.javaClass.getDeclaredField(fieldName)
                            .apply { isAccessible = true }
                            .get(instance)
                    }.getOrNull()?.let { value -> put(fieldName, value) }
                }
            }
        if (originals.isNotEmpty()) {
            statusViewModelOriginals[instance] = originals
        }
    }

    private fun applyStatusViewModels() {
        val entries =
            synchronized(statusViewModelOriginals) {
                statusViewModelOriginals.entries.toList()
            }
        entries.forEach { (instance, originals) ->
            applyStatusViewModel(instance, originals)
        }
    }

    private fun applyStatusViewModel(
        instance: Any,
        originals: Map<String, Any?> =
            synchronized(statusViewModelOriginals) {
                statusViewModelOriginals[instance]
            } ?: emptyMap(),
    ) {
        if (shouldHideStatusBar()) {
            val hiddenFlow = falseFlow() ?: return
            STATUS_VIEW_MODEL_FIELDS.forEach { fieldName ->
                setFinalField(instance, fieldName, hiddenFlow)
            }
            return
        }
        originals.forEach { (fieldName, value) ->
            setFinalField(instance, fieldName, value)
        }
    }

    private fun falseFlow(): Any? {
        val flowKt = loadClass("kotlinx.coroutines.flow.FlowKt") ?: return null
        val flowOf =
            HostReflection.findMethod(flowKt, "flowOf", parameterCount = 1) ?: return null
        return runCatching { flowOf.invoke(null, java.lang.Boolean.FALSE) }.getOrNull()
    }

    private fun setFinalField(
        instance: Any,
        fieldName: String,
        value: Any?,
    ) {
        runCatching {
            val field = instance.javaClass.getDeclaredField(fieldName)
            field.isAccessible = true
            val modifiers = java.lang.reflect.Field::class.java.getDeclaredField("modifiers")
            modifiers.isAccessible = true
            modifiers.setInt(field, field.modifiers and java.lang.reflect.Modifier.FINAL.inv())
            field.set(instance, value)
        }.onFailure { OEnhanceLog.w("替换运营商 Flow 失败：$fieldName", it) }
    }

    private fun carrierRegion(view: View): CarrierRegion? {
        val id = view.id
        when (id) {
            OPERATOR_NAME_TEXT_ID,
            OPERATOR_NAME_FRAME_ID -> return CarrierRegion.STATUS_BAR
            KEYGUARD_CARRIER_TEXT_ID -> return CarrierRegion.LOCKSCREEN
            QS_CARRIER_TEXT_ID,
            QS_FOOTER_CARRIER_TEXT_ID -> return CarrierRegion.CONTROL_CENTER
            SHADE_CARRIER_TEXT_ID -> return CarrierRegion.NOTIFICATION_CENTER
        }
        return when (view.javaClass.name) {
            OPLUS_STAT_CARRIER_TEXT_CLASS -> CarrierRegion.LOCKSCREEN
            OPLUS_QS_CARRIER_TEXT_CLASS,
            OPLUS_SECOND_CARRIER_TEXT_CLASS -> CarrierRegion.CONTROL_CENTER
            else -> null
        }
    }

    private companion object {
        val STATUS_VIEW_MODEL_FIELDS =
            listOf(
                "isShowOperatorNameFeature",
                "oplusShouldShowOperatorName",
                "shouldShowOperatorNameView",
            )
        const val OPLUS_STAT_CARRIER_TEXT_CLASS =
            "com.oplus.systemui.statusbar.widget.OplusStatCarrierText"
        const val OPLUS_QS_CARRIER_TEXT_CLASS =
            "com.oplus.systemui.qs.widget.OplusQSCarrierText"
        const val OPLUS_SECOND_CARRIER_TEXT_CLASS =
            "com.oplus.systemui.qs.widget.OplusSecondCarrierText"
    }

    private enum class CarrierRegion {
        STATUS_BAR,
        NOTIFICATION_CENTER,
        CONTROL_CENTER,
        LOCKSCREEN,
    }

    private fun shouldHideStatusBar(): Boolean =
        currentSettings.isFeatureEnabled(feature)

    private fun shouldHide(surface: HideCarrierSurface): Boolean =
        shouldHideStatusBar() && currentSettings.isHideCarrierSurfaceEnabled(surface)

    private fun shouldHide(region: CarrierRegion): Boolean =
        when (region) {
            CarrierRegion.STATUS_BAR -> shouldHideStatusBar()
            CarrierRegion.NOTIFICATION_CENTER ->
                shouldHide(HideCarrierSurface.NOTIFICATION_CENTER)
            CarrierRegion.CONTROL_CENTER ->
                shouldHide(HideCarrierSurface.CONTROL_CENTER)
            CarrierRegion.LOCKSCREEN ->
                shouldHide(HideCarrierSurface.LOCKSCREEN)
        }

    private fun applyCarrierVisibility(
        view: View,
        expectedRegion: CarrierRegion? = null,
    ) {
        postOnMain {
            if (disposed) return@postOnMain
            applyCarrierVisibilityNow(view, expectedRegion)
        }
    }

    private fun applyCarrierVisibilityNow(
        view: View,
        expectedRegion: CarrierRegion? = null,
    ) {
        val region = expectedRegion ?: carrierRegion(view) ?: return
        seenCarrierViews.add(view)
        if (shouldHide(region)) {
            hideCarrier(view)
        } else {
            restoreCarrier(view)
        }
    }

    private fun hideCarrier(
        view: View,
        refreshOriginalVisibility: Boolean = false,
    ) {
        synchronized(originalVisibility) {
            if (refreshOriginalVisibility || !originalVisibility.containsKey(view)) {
                originalVisibility[view] = view.visibility
            }
        }
        if (view.visibility != View.GONE) {
            view.visibility = View.GONE
        }
    }

    private fun restoreCarrier(view: View) {
        val original =
            synchronized(originalVisibility) {
                originalVisibility.remove(view)
            }
        if (original != null && view.visibility != original) {
            view.visibility = original
        }
    }

    private fun applyToTrackedViews() {
        val trackedViews =
            buildSet {
                synchronized(seenCarrierViews) {
                    addAll(seenCarrierViews.toList())
                }
                synchronized(originalVisibility) {
                    addAll(originalVisibility.keys.toList())
                }
            }
        trackedViews.forEach { view ->
            val region = carrierRegion(view)
            if (region == null) {
                seenCarrierViews.remove(view)
                restoreCarrier(view)
            } else {
                seenCarrierViews.add(view)
                if (shouldHide(region)) {
                    hideCarrier(view)
                } else {
                    restoreCarrier(view)
                }
            }
        }
    }

    private fun restoreTrackedViews() {
        synchronized(originalVisibility) {
            originalVisibility.keys.toList()
        }.forEach(::restoreCarrier)
    }

    private fun postOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun applyFeatureOption() {
        val option = loadClass(CUSTOMIZE_FEATURE_OPTION_CLASS) ?: return
        val native = originalFeatureOption[option] ?: true
        HookReflection.setStaticBoolean(
            option,
            "sIsShowOperatorName",
            !shouldHideStatusBar() && native,
        )
    }

    private fun restoreFeatureOption() {
        val option = loadClass(CUSTOMIZE_FEATURE_OPTION_CLASS) ?: return
        val native = originalFeatureOption[option] ?: true
        HookReflection.setStaticBoolean(option, "sIsShowOperatorName", native)
    }

    private fun loadClass(name: String): Class<out Any>? =
        runCatching { hostLoader.loadClass(name) }
            .onFailure { OEnhanceLog.w("未找到运营商相关类：$name") }
            .getOrNull()
}

private object HookReflection {
    fun allMethods(type: Class<out Any>): List<java.lang.reflect.Method> {
        val result = mutableListOf<java.lang.reflect.Method>()
        var current: Class<*>? = type
        while (current != null) {
            result += current.declaredMethods
            current = current.superclass
        }
        return result
    }

    fun setStaticBoolean(
        type: Class<out Any>,
        fieldName: String,
        value: Boolean,
    ): Boolean =
        runCatching {
            type.getDeclaredField(fieldName).apply { isAccessible = true }
                .setBoolean(null, value)
        }.isSuccess
}
