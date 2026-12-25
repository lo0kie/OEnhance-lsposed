package com.lookie.oenhance.inject

import android.content.Context
import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.View
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.ref.WeakReference
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

internal data class LauncherMultiTriggerProfile(
    val refreshMethod: String,
)

internal object LauncherMultiTriggerProfiles {
    /** 17.6.3（versionCode 170060003）起 MultiTriggerPanelView 的混淆编号整体重排。 */
    const val RENAMED_MIN_VERSION_CODE = 170060003L

    val legacy = LauncherMultiTriggerProfile(refreshMethod = "w")
    val current = LauncherMultiTriggerProfile(refreshMethod = ColorOsTargets.LAUNCHER_MULTI_TRIGGER_PANEL_REFRESH)

    fun select(versionCode: Long?): LauncherMultiTriggerProfile =
        if (versionCode != null && versionCode < RENAMED_MIN_VERSION_CODE) legacy else current
}

internal class LauncherMultiTriggerPanelHook(
    private val profile: LauncherMultiTriggerProfile = LauncherMultiTriggerProfiles.current,
) : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN)
    private val feature = EnhancementFeature.REMOVE_RECENT_SPLIT_SCREEN
    private val hiddenLogged = AtomicBoolean(false)
    private val selectionBlockedLogged = AtomicBoolean(false)
    private val failureLogged = AtomicBoolean(false)

    @Volatile
    private var featureEnabled = false

    @Volatile
    private var restoringNative = false

    private var splitOption: Any? = null
    private var floatOption: Any? = null
    private var capsuleOption: Any? = null
    private var selectionType: Class<*>? = null
    private var entriesField: Field? = null
    private var controllerField: Field? = null
    private var backgroundField: Field? = null
    private var geometryField: Field? = null
    private var geometryOptionAxis: Method? = null
    private var geometryRectLookup: Method? = null
    private var normalRectField: Field? = null
    private var expandRectField: Field? = null
    private var zoomOutRectField: Field? = null
    private var controllerRectUpdate: Method? = null
    private var panelRefresh: Method? = null
    @Volatile private var panelRef: WeakReference<View>? = null
    @Volatile private var panelObjectRef: WeakReference<Any>? = null

    private val restoreLock = Any()
    private val hiddenEntryViews = ArrayList<HiddenEntryView>()
    private val originalGeometryRects = ArrayList<GeometryRects>()

    private val entryAccessors = ConcurrentHashMap<Class<*>, EntryAccessors>()
    private val backgroundRectsFields = ConcurrentHashMap<Class<*>, Field>()
    private val backgroundElementAccessors =
        ConcurrentHashMap<Class<*>, BackgroundElementAccessors>()
    private val geometryHookClasses = ConcurrentHashMap<Class<*>, Boolean>()

    private data class EntryAccessors(
        val selection: Field,
        val views: List<Field>,
    )

    private data class BackgroundElementAccessors(
        val selection: Field,
        val paint: Field,
    )

    private data class GeometryEntry(
        val option: Any,
        val axis: Int,
        val normal: RectF,
        val expand: RectF,
        val zoomOut: RectF,
    )

    private data class HiddenEntryView(
        val target: WeakReference<View>,
        val visibility: Int,
    )

    private data class GeometryRects(
        val targetNormal: WeakReference<RectF>,
        val targetExpand: WeakReference<RectF>,
        val targetZoomOut: WeakReference<RectF>,
        val normal: RectF,
        val expand: RectF,
        val zoomOut: RectF,
    )

    override fun onHookHost() {
        restoringNative = false
        val panelType =
            runCatching { hostLoader.loadClass(ColorOsTargets.LAUNCHER_MULTI_TRIGGER_PANEL) }
                .onFailure { OEnhanceLog.w("未找到上滑多任务面板类", it) }
                .getOrNull() ?: return
        val selectionClass = resolveSelectionClass(panelType)
        val split =
            selectionClass?.let {
                resolveOption(
                    selectionClass = it,
                    fieldName = ColorOsTargets.LAUNCHER_SELECTION_SPLIT_FIELD,
                    enumName = "SPLIT_WINDOW",
                    ordinal = SPLIT_WINDOW_ORDINAL,
                )
            }
        if (split == null) {
            OEnhanceLog.w("未解析到上滑多任务面板分屏入口，功能保持原生行为")
            return
        }
        splitOption = split
        selectionType = split.javaClass
        floatOption =
            resolveOption(
                selectionClass = split.javaClass,
                fieldName = ColorOsTargets.LAUNCHER_SELECTION_FLOAT_FIELD,
                enumName = "FLOATING_WINDOW",
                ordinal = FLOAT_WINDOW_ORDINAL,
            )
        capsuleOption =
            resolveOption(
                selectionClass = split.javaClass,
                fieldName = ColorOsTargets.LAUNCHER_SELECTION_CAPSULE_FIELD,
                enumName = "CAPSULE",
                ordinal = CAPSULE_ORDINAL,
            )

        val entries =
            HostReflection.findField(
                panelType,
                ColorOsTargets.LAUNCHER_MULTI_TRIGGER_ENTRIES_FIELD,
            )?.takeIf { List::class.java.isAssignableFrom(it.type) }
                ?: findFieldByType(panelType) { List::class.java.isAssignableFrom(it) }
        entriesField = entries

        val controller =
            HostReflection.findField(
                panelType,
                ColorOsTargets.LAUNCHER_MULTI_TRIGGER_CONTROLLER_FIELD,
            )?.takeIf { looksLikeController(it.type) } ?: findControllerField(panelType)
        val background =
            HostReflection.findField(
                panelType,
                ColorOsTargets.LAUNCHER_MULTI_TRIGGER_BACKGROUND_FIELD,
            )?.takeIf { looksLikeBackground(it.type) } ?: findBackgroundField(panelType)
        controllerField = controller
        backgroundField = background

        if (controller != null) {
            resolveGeometryAccessors(controller.type)
            if (background != null) {
                controllerRectUpdate =
                    HostReflection.findMethod(
                        controller.type,
                        ColorOsTargets.LAUNCHER_CONTROLLER_RECT_UPDATE,
                        parameterCount = 1,
                    ) { method ->
                        method.parameterTypes[0] == background.type &&
                            method.returnType == Void.TYPE
                    }
            }
        }

        val installed = ArrayList<String>(6)

        if (entries != null) {
            val refresh =
                HostReflection.findMethod(
                    panelType,
                    profile.refreshMethod,
                    parameterCount = 0,
                ) { method -> method.returnType == Void.TYPE }
            if (refresh != null) {
                panelRefresh = refresh
                hookMethod(refresh).intercept { param ->
                    val result = param.callOriginal()
                    val panel = param.instanceOrNull<Any>()
                    val panelView = param.instanceOrNull<View>()
                    if (panel != null) panelObjectRef = WeakReference(panel)
                    if (panelView != null) panelRef = WeakReference(panelView)
                    if (updateEnabled() && panel != null) {
                        pruneReleasedTargets()
                        val controllerInstance =
                            controllerField?.let { field ->
                                runCatching { field.get(panel) }.getOrNull()
                            }
                        if (controllerInstance != null) {
                            val installedNow = ensureGeometryHooks(controllerInstance)
                            if (installedNow) syncControllerGeometry(controllerInstance, panel)
                        }
                        runCatching { hideSplitEntries(panel) }
                            .onFailure {
                                logFailure("隐藏上滑多任务面板分屏入口失败", it)
                            }
                        panelView?.requestLayout()
                    }
                    result
                }
                installed += "面板刷新"
            } else {
                OEnhanceLog.w("未找到上滑多任务面板刷新入口")
            }
        } else {
            OEnhanceLog.w("未找到上滑多任务面板入口列表字段")
        }

        if (controller != null) {
            installControllerHooks(controller, installed)
        } else {
            OEnhanceLog.w("未找到上滑多任务面板控制器字段")
        }

        if (background != null) {
            val onDraw =
                HostReflection.findMethod(
                    background.type,
                    ColorOsTargets.LAUNCHER_BACKGROUND_ON_DRAW,
                    parameterCount = 1,
                ) { method ->
                    method.parameterTypes[0] == Canvas::class.java &&
                        method.returnType == Void.TYPE
                }
            if (onDraw != null) {
                hookMethod(onDraw).intercept { param ->
                    if (!featureEnabled) return@intercept param.callOriginal()
                    val backgroundView =
                        param.instanceOrNull<Any>() ?: return@intercept param.callOriginal()
                    val suppressed =
                        runCatching { suppressSplitBackground(backgroundView) }
                            .onFailure {
                                logFailure("隐藏上滑多任务面板分屏背景失败", it)
                            }
                            .getOrDefault(emptyList())
                    if (suppressed.isEmpty()) return@intercept param.callOriginal()
                    return@intercept try {
                        param.callOriginal()
                    } finally {
                        for ((paint, alpha) in suppressed) paint.alpha = alpha
                    }
                }
                installed += "分屏背景"
            } else {
                OEnhanceLog.w("未找到上滑多任务面板背景绘制入口")
            }
        } else {
            OEnhanceLog.w("未找到上滑多任务面板背景字段")
        }

        if (installed.isEmpty()) {
            OEnhanceLog.w("上滑多任务面板 Hook 未安装")
        } else {
            OEnhanceLog.i("上滑多任务面板 Hook 安装完成：${installed.joinToString("、")}")
        }
    }

    override fun restoreNativeState() {
        featureEnabled = false
        restoringNative = true
        geometryHookClasses.clear()
        hiddenLogged.set(false)
        selectionBlockedLogged.set(false)

        val panelViewRef = panelRef
        val panelRef = panelObjectRef
        val refresh = panelRefresh
        val hiddenViews: List<HiddenEntryView>
        val geometryRects: List<GeometryRects>
        synchronized(restoreLock) {
            hiddenViews = hiddenEntryViews.toList()
            hiddenEntryViews.clear()
            geometryRects = originalGeometryRects.toList()
            originalGeometryRects.clear()
        }
        val restore =
            Runnable {
                val panel = panelRef?.get()
                if (panel != null && refresh != null) {
                    try {
                        refresh.invoke(panel)
                    } catch (error: Throwable) {
                        logFailure("刷新上滑多任务面板原生状态失败", error)
                    }
                }
                hiddenViews.forEach { hidden ->
                    val view = hidden.target.get() ?: return@forEach
                    try {
                        view.visibility = hidden.visibility
                    } catch (_: Throwable) {
                        return@forEach
                    }
                }
                geometryRects.forEach { snapshot ->
                    try {
                        snapshot.targetNormal.get()?.set(snapshot.normal)
                        snapshot.targetExpand.get()?.set(snapshot.expand)
                        snapshot.targetZoomOut.get()?.set(snapshot.zoomOut)
                    } catch (_: Throwable) {
                        return@forEach
                    }
                }
                panelViewRef?.get()?.let { panelView ->
                    panelView.requestLayout()
                    panelView.invalidate()
                }
            }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            restore.run()
        } else {
            Handler(Looper.getMainLooper()).post(restore)
        }
        OEnhanceLog.i("上滑多任务面板已恢复原生分屏入口与布局")
    }

    private fun installControllerHooks(controller: Field, installed: MutableList<String>) {
        val selection = selectionType ?: return
        val controllerType = controller.type

        val isSupported =
            HostReflection.findMethod(
                controllerType,
                ColorOsTargets.LAUNCHER_CONTROLLER_IS_SUPPORTED,
                parameterCount = 1,
            ) { method ->
                method.parameterTypes[0] == selection &&
                    method.returnType == Boolean::class.javaPrimitiveType
            }
        if (isSupported != null) {
            hookMethod(isSupported).intercept { param ->
                if (featureEnabled && isSplit(param.args.getOrNull(0))) {
                    if (selectionBlockedLogged.compareAndSet(false, true)) {
                        OEnhanceLog.i("已禁用上滑多任务面板分屏入口的可选状态")
                    }
                    false
                } else {
                    param.callOriginal()
                }
            }
            installed += "可选状态"
        } else {
            OEnhanceLog.w("未找到上滑多任务面板分屏可选状态入口")
        }

        val setSupported =
            HostReflection.findMethod(
                controllerType,
                ColorOsTargets.LAUNCHER_CONTROLLER_SET_SUPPORTED,
                parameterCount = 2,
            ) { method ->
                method.parameterTypes[0] == selection &&
                    method.parameterTypes[1] == Boolean::class.javaPrimitiveType &&
                    method.returnType == Void.TYPE
            }
        if (setSupported != null) {
            hookMethod(setSupported).intercept { param ->
                val enabled = updateEnabled()
                param.instanceOrNull<Any>()?.let { controllerInstance ->
                    ensureGeometryHooks(controllerInstance)
                }
                if (enabled && isSplit(param.args.getOrNull(0)) && param.args.size > 1) {
                    param.args[1] = false
                }
                param.callOriginal()
            }
            installed += "支持状态"
        } else {
            OEnhanceLog.w("未找到上滑多任务面板分屏支持状态入口")
        }
    }

    private fun updateEnabled(): Boolean {
        if (restoringNative) {
            featureEnabled = false
            return false
        }
        val enabled = session.isEffective(feature)
        featureEnabled = enabled
        return enabled
    }

    private fun ensureGeometryHooks(controller: Any): Boolean {
        val field = geometryField ?: return false
        val geometry = runCatching { field.get(controller) }.getOrNull() ?: return false
        val geometryType = geometry.javaClass
        if (geometryHookClasses.putIfAbsent(geometryType, true) != null) return false
        return installGeometryHooks(geometryType)
    }

    private fun installGeometryHooks(geometryType: Class<*>): Boolean {
        val selectArea =
            geometryType.declaredMethods.firstOrNull { method ->
                !method.isSynthetic &&
                    !method.isBridge &&
                    method.name == ColorOsTargets.LAUNCHER_GEOMETRY_SELECT_AREA &&
                    method.parameterCount == 4 &&
                    method.parameterTypes[0] == Float::class.javaPrimitiveType &&
                    method.parameterTypes[1] == Int::class.javaPrimitiveType &&
                    method.parameterTypes[2] == Int::class.javaPrimitiveType &&
                    method.parameterTypes[3] == Int::class.javaPrimitiveType &&
                    method.returnType == Int::class.javaPrimitiveType
            }
                ?: geometryType.declaredMethods.firstOrNull { method ->
                    !method.isSynthetic &&
                        !method.isBridge &&
                        method.parameterCount == 4 &&
                        method.parameterTypes[0] == Float::class.javaPrimitiveType &&
                        method.parameterTypes[1] == Int::class.javaPrimitiveType &&
                        method.parameterTypes[2] == Int::class.javaPrimitiveType &&
                        method.parameterTypes[3] == Int::class.javaPrimitiveType &&
                        method.returnType == Int::class.javaPrimitiveType
                }
        val updateRects =
            geometryType.declaredMethods.firstOrNull { method ->
                !method.isSynthetic &&
                    !method.isBridge &&
                    method.name == ColorOsTargets.LAUNCHER_GEOMETRY_UPDATE_RECTS &&
                    method.parameterCount == 5 &&
                    method.parameterTypes[0] == Boolean::class.javaPrimitiveType &&
                    method.parameterTypes[1] == Boolean::class.javaPrimitiveType &&
                    method.parameterTypes[2] == Resources::class.java &&
                    method.parameterTypes[3] == Int::class.javaPrimitiveType &&
                    method.parameterTypes[4] == Int::class.javaPrimitiveType &&
                    method.returnType == Void.TYPE
            }
                ?: geometryType.declaredMethods.firstOrNull { method ->
                    !method.isSynthetic &&
                        !method.isBridge &&
                        method.parameterCount == 5 &&
                        method.parameterTypes[0] == Boolean::class.javaPrimitiveType &&
                        method.parameterTypes[1] == Boolean::class.javaPrimitiveType &&
                        method.parameterTypes[2] == Resources::class.java &&
                        method.parameterTypes[3] == Int::class.javaPrimitiveType &&
                        method.parameterTypes[4] == Int::class.javaPrimitiveType &&
                        method.returnType == Void.TYPE
                }
        var installed = 0
        if (selectArea != null) {
            hookMethod(selectArea).intercept { param ->
                val axis = param.callOriginal() as? Int ?: return@intercept null
                if (!featureEnabled) return@intercept axis
                val geometry = param.instanceOrNull<Any>() ?: return@intercept axis
                runCatching { remapSplitAxis(geometry, axis) }
                    .onFailure { logFailure("重映射上滑多任务面板可选区域失败", it) }
                    .getOrDefault(axis)
            }
            installed += 1
        }
        if (updateRects != null) {
            hookMethod(updateRects).intercept { param ->
                val result = param.callOriginal()
                if (updateEnabled()) {
                    val geometry = param.instanceOrNull<Any>()
                    if (geometry != null) {
                        val changed =
                            runCatching { adaptGeometry(geometry) }
                                .onFailure {
                                    logFailure("调整上滑多任务面板剩余入口宽度失败", it)
                                }
                                .getOrDefault(false)
                        if (changed) panelRef?.get()?.requestLayout()
                    }
                }
                result
            }
            installed += 1
        }
        if (installed > 0) {
            OEnhanceLog.i(
                "上滑多任务面板几何适配 Hook 安装完成：${geometryType.simpleName} " +
                    "($installed/2)",
            )
        } else {
            OEnhanceLog.w("未找到上滑多任务面板几何适配入口：${geometryType.simpleName}")
        }
        return installed > 0
    }

    private fun syncControllerGeometry(controller: Any, panel: Any) {
        val update = controllerRectUpdate ?: return
        val background = backgroundField?.let { field ->
            runCatching { field.get(panel) }.getOrNull()
        } ?: return
        runCatching { update.invoke(controller, background) }
            .onFailure { logFailure("同步上滑多任务面板自适应宽度失败", it) }
    }

    private fun hideSplitEntries(panel: Any) {
        val field = entriesField ?: return
        val entries = field.get(panel) as? List<*> ?: return
        var hiddenViews = 0
        for (entry in entries) {
            if (entry == null) continue
            val accessors = entryAccessorsFor(entry.javaClass) ?: continue
            if (!isSplit(accessors.selection.get(entry))) continue
            for (viewField in accessors.views) {
                val view = viewField.get(entry) as? View ?: continue
                if (view.visibility != View.GONE) {
                    rememberHiddenEntryView(view)
                    view.visibility = View.GONE
                    hiddenViews += 1
                }
            }
        }
        if (hiddenViews > 0 && hiddenLogged.compareAndSet(false, true)) {
            OEnhanceLog.i("已隐藏上滑多任务面板左侧分屏入口")
        }
    }

    private fun suppressSplitBackground(background: Any): List<Pair<Paint, Int>> {
        val rectsField =
            backgroundRectsFields[background.javaClass]
                ?: run {
                    val found =
                        HostReflection.findField(
                            background.javaClass,
                            ColorOsTargets.LAUNCHER_BACKGROUND_RECTS_FIELD,
                        ) ?: findFieldByType(background.javaClass) {
                            List::class.java.isAssignableFrom(it)
                        } ?: return emptyList()
                    found.accessible()
                    backgroundRectsFields[background.javaClass] = found
                    found
                }
        val rects = rectsField.get(background) as? List<*> ?: return emptyList()
        val suppressed = ArrayList<Pair<Paint, Int>>(1)
        for (element in rects) {
            if (element == null) continue
            val accessors =
                backgroundElementAccessors[element.javaClass]
                    ?: buildBackgroundElementAccessors(element.javaClass)?.also {
                        backgroundElementAccessors[element.javaClass] = it
                    }
                    ?: continue
            if (!isSplit(accessors.selection.get(element))) continue
            val paint = accessors.paint.get(element) as? Paint ?: continue
            suppressed += paint to paint.alpha
            paint.alpha = 0
        }
        return suppressed
    }

    private fun adaptGeometry(geometry: Any): Boolean {
        val split = splitOption ?: return false
        val normalField = normalRectField ?: return false
        val expandField = expandRectField ?: return false
        val zoomOutField = zoomOutRectField ?: return false
        val options = ArrayList<Any>(3)
        options += split
        floatOption?.let { options += it }
        capsuleOption?.let { options += it }

        val entries = ArrayList<GeometryEntry>(options.size)
        for (option in options) {
            val axis = axisOfOption(geometry, option) ?: continue
            if (axis < 0 || entries.any { it.axis == axis }) continue
            val info = rectInfo(geometry, axis) ?: continue
            val normal = runCatching { normalField.get(info) as? RectF }.getOrNull() ?: continue
            val expand = runCatching { expandField.get(info) as? RectF }.getOrNull() ?: continue
            val zoomOut = runCatching { zoomOutField.get(info) as? RectF }.getOrNull() ?: continue
            entries += GeometryEntry(option, axis, normal, expand, zoomOut)
        }
        if (entries.size < 2 || entries.none { it.option === split }) return false

        var minCenterX = Float.POSITIVE_INFINITY
        var maxCenterX = Float.NEGATIVE_INFINITY
        var minCenterY = Float.POSITIVE_INFINITY
        var maxCenterY = Float.NEGATIVE_INFINITY
        var minLeft = Float.POSITIVE_INFINITY
        var maxRight = Float.NEGATIVE_INFINITY
        var minTop = Float.POSITIVE_INFINITY
        var maxBottom = Float.NEGATIVE_INFINITY
        for (entry in entries) {
            val normal = entry.normal
            minCenterX = minOf(minCenterX, normal.centerX())
            maxCenterX = maxOf(maxCenterX, normal.centerX())
            minCenterY = minOf(minCenterY, normal.centerY())
            maxCenterY = maxOf(maxCenterY, normal.centerY())
            minLeft = minOf(minLeft, normal.left)
            maxRight = maxOf(maxRight, normal.right)
            minTop = minOf(minTop, normal.top)
            maxBottom = maxOf(maxBottom, normal.bottom)
        }
        val horizontal = (maxCenterX - minCenterX) >= (maxCenterY - minCenterY)
        val spanStart = if (horizontal) minLeft else minTop
        val spanEnd = if (horizontal) maxRight else maxBottom
        entries.sortWith(
            compareBy { entry ->
                if (horizontal) entry.normal.centerX() else entry.normal.centerY()
            },
        )
        var gap = Float.POSITIVE_INFINITY
        for (index in 0 until entries.lastIndex) {
            val previous = entries[index].normal
            val next = entries[index + 1].normal
            val candidate =
                if (horizontal) {
                    next.left - previous.right
                } else {
                    next.top - previous.bottom
                }
            if (candidate > 0f && candidate < gap) gap = candidate
        }
        if (gap == Float.POSITIVE_INFINITY) gap = 0f
        val remainingCount = entries.count { entry -> entry.option !== split }
        if (remainingCount == 0) return false
        val available = (spanEnd - spanStart) - gap * (remainingCount - 1)
        if (available <= 0f) return false
        val slotLength = available / remainingCount

        var changed = false
        var remainingIndex = 0
        for (entry in entries) {
            if (entry.option === split) continue
            val oldNormal = RectF(entry.normal)
            val newNormal = RectF(oldNormal)
            val start = spanStart + remainingIndex * (slotLength + gap)
            remainingIndex += 1
            if (horizontal) {
                newNormal.left = start
                newNormal.right = start + slotLength
            } else {
                newNormal.top = start
                newNormal.bottom = start + slotLength
            }
            val newExpand = RectF(entry.expand)
            val newZoomOut = RectF(entry.zoomOut)
            rememberGeometryRects(entry)
            if (horizontal) {
                val offset = newNormal.centerX() - oldNormal.centerX()
                newExpand.offset(offset, 0f)
                newZoomOut.offset(offset, 0f)
            } else {
                val offset = newNormal.centerY() - oldNormal.centerY()
                newExpand.offset(0f, offset)
                newZoomOut.offset(0f, offset)
            }
            if (entry.normal.copyFrom(newNormal)) changed = true
            if (entry.expand.copyFrom(newExpand)) changed = true
            if (entry.zoomOut.copyFrom(newZoomOut)) changed = true
        }
        return changed
    }

    private fun rememberHiddenEntryView(view: View) {
        synchronized(restoreLock) {
            hiddenEntryViews.removeAll { entry -> entry.target.get() == null }
            if (hiddenEntryViews.none { entry -> entry.target.get() === view }) {
                hiddenEntryViews += HiddenEntryView(
                    target = WeakReference(view),
                    visibility = view.visibility,
                )
            }
        }
    }

    private fun rememberGeometryRects(entry: GeometryEntry) {
        synchronized(restoreLock) {
            originalGeometryRects.removeAll { snapshot ->
                snapshot.targetNormal.get() == null ||
                    snapshot.targetExpand.get() == null ||
                    snapshot.targetZoomOut.get() == null
            }
            val remembered =
                originalGeometryRects.any { snapshot ->
                    snapshot.targetNormal.get() === entry.normal &&
                        snapshot.targetExpand.get() === entry.expand &&
                        snapshot.targetZoomOut.get() === entry.zoomOut
                }
            if (!remembered) {
                originalGeometryRects += GeometryRects(
                    targetNormal = WeakReference(entry.normal),
                    targetExpand = WeakReference(entry.expand),
                    targetZoomOut = WeakReference(entry.zoomOut),
                    normal = RectF(entry.normal),
                    expand = RectF(entry.expand),
                    zoomOut = RectF(entry.zoomOut),
                )
            }
        }
    }

    private fun pruneReleasedTargets() {
        synchronized(restoreLock) {
            hiddenEntryViews.removeAll { entry -> entry.target.get() == null }
            originalGeometryRects.removeAll { snapshot ->
                snapshot.targetNormal.get() == null ||
                    snapshot.targetExpand.get() == null ||
                    snapshot.targetZoomOut.get() == null
            }
        }
    }

    private fun remapSplitAxis(geometry: Any, axis: Int): Int {
        if ((axis and AXIS_ROW_MASK) != AXIS_TRIGGER_ROW) return axis
        val candidates =
            listOfNotNull(floatOption, capsuleOption)
                .mapNotNull { option -> axisOfOption(geometry, option)?.takeIf { it >= 0 } }
                .distinct()
        if (candidates.isEmpty()) return axis
        if (candidates.size == 1) return candidates[0]
        val column = axis and AXIS_COLUMN_MASK
        return candidates.minByOrNull { candidate ->
            kotlin.math.abs((candidate and AXIS_COLUMN_MASK) - column)
        } ?: axis
    }

    private fun axisOfOption(geometry: Any, option: Any): Int? =
        geometryOptionAxis?.let { method ->
            runCatching { method.invoke(geometry, option) as? Int }.getOrNull()
        }

    private fun rectInfo(geometry: Any, axis: Int): Any? =
        geometryRectLookup?.let { method ->
            runCatching { method.invoke(geometry, axis) }.getOrNull()
        }

    private fun resolveGeometryAccessors(controllerType: Class<*>) {
        val selection = selectionType ?: return
        val field =
            HostReflection.findField(
                controllerType,
                ColorOsTargets.LAUNCHER_CONTROLLER_GEOMETRY_FIELD,
            )?.takeIf { supportsGeometry(it.type, selection) }
                ?: controllerType.declaredFields.firstOrNull { candidate ->
                    supportsGeometry(candidate.type, selection)
                }?.also { it.accessible() }
        if (field == null) {
            OEnhanceLog.w("未找到上滑多任务面板几何控制器")
            return
        }
        geometryField = field
        val geometryType = field.type
        geometryOptionAxis =
            HostReflection.findMethod(
                geometryType,
                ColorOsTargets.LAUNCHER_GEOMETRY_OPTION_AXIS,
                parameterCount = 1,
            ) { method ->
                method.parameterTypes[0] == selection &&
                    method.returnType == Int::class.javaPrimitiveType
            }
        geometryRectLookup =
            HostReflection.findMethod(
                geometryType,
                ColorOsTargets.LAUNCHER_GEOMETRY_RECT,
                parameterCount = 1,
            ) { method ->
                method.parameterTypes[0] == Int::class.javaPrimitiveType &&
                    hasThreeRectFields(method.returnType)
            }
        val rectType = geometryRectLookup?.returnType ?: return
        normalRectField =
            HostReflection.findField(rectType, ColorOsTargets.LAUNCHER_RECT_NORMAL_FIELD)
                ?.takeIf { it.type == RectF::class.java }
        expandRectField =
            HostReflection.findField(rectType, ColorOsTargets.LAUNCHER_RECT_EXPAND_FIELD)
                ?.takeIf { it.type == RectF::class.java }
        zoomOutRectField =
            HostReflection.findField(rectType, ColorOsTargets.LAUNCHER_RECT_ZOOM_OUT_FIELD)
                ?.takeIf { it.type == RectF::class.java }
        if (normalRectField == null || expandRectField == null || zoomOutRectField == null) {
            val rectFields = rectType.declaredFields.filter { it.type == RectF::class.java }
            normalRectField = normalRectField ?: rectFields.getOrNull(0)
            expandRectField = expandRectField ?: rectFields.getOrNull(1)
            zoomOutRectField = zoomOutRectField ?: rectFields.getOrNull(2)
        }
        normalRectField?.accessible()
        expandRectField?.accessible()
        zoomOutRectField?.accessible()
    }

    private fun supportsGeometry(type: Class<*>, selection: Class<*>): Boolean {
        val methods = type.methods.toList() + type.declaredMethods
        val hasOptionAxis =
            methods.any { method ->
                method.parameterCount == 1 &&
                    method.parameterTypes[0] == selection &&
                    method.returnType == Int::class.javaPrimitiveType
            }
        val hasRectLookup =
            methods.any { method ->
                method.parameterCount == 1 &&
                    method.parameterTypes[0] == Int::class.javaPrimitiveType &&
                    hasThreeRectFields(method.returnType)
            }
        return hasOptionAxis && hasRectLookup
    }

    private fun hasThreeRectFields(type: Class<*>): Boolean =
        type.declaredFields.count { field -> field.type == RectF::class.java } >= 3

    private fun entryAccessorsFor(type: Class<*>): EntryAccessors? {
        entryAccessors[type]?.let { return it }
        val selectionField =
            type.declaredFields.firstOrNull { field ->
                selectionType != null && field.type == selectionType
            } ?: HostReflection.findField(type, ColorOsTargets.LAUNCHER_ENTRY_SELECTION_FIELD)
                ?: return null
        val viewFields =
            type.declaredFields
                .filter { field -> field.type == View::class.java }
                .ifEmpty {
                    listOfNotNull(
                        HostReflection.findField(
                            type,
                            ColorOsTargets.LAUNCHER_ENTRY_NORMAL_VIEW_FIELD,
                        ),
                        HostReflection.findField(
                            type,
                            ColorOsTargets.LAUNCHER_ENTRY_SELECTED_VIEW_FIELD,
                        ),
                    )
                }
        if (viewFields.isEmpty()) return null
        selectionField.accessible()
        viewFields.forEach { field -> field.accessible() }
        return EntryAccessors(selectionField, viewFields).also { entryAccessors[type] = it }
    }

    private fun buildBackgroundElementAccessors(
        type: Class<*>,
    ): BackgroundElementAccessors? {
        val selectionField =
            type.declaredFields.firstOrNull { field ->
                selectionType != null && field.type == selectionType
            } ?: HostReflection.findField(
                type,
                ColorOsTargets.LAUNCHER_BACKGROUND_SELECTION_FIELD,
            ) ?: return null
        val paintField =
            type.declaredFields.firstOrNull { field -> field.type == Paint::class.java }
                ?: HostReflection.findField(
                    type,
                    ColorOsTargets.LAUNCHER_BACKGROUND_PAINT_FIELD,
                ) ?: return null
        selectionField.accessible()
        paintField.accessible()
        return BackgroundElementAccessors(selectionField, paintField)
    }

    private fun resolveSelectionClass(panelType: Class<*>): Class<*>? =
        runCatching { hostLoader.loadClass(ColorOsTargets.LAUNCHER_SELECTION_OPTIONS) }
            .getOrNull()
            ?: panelType.declaredMethods
                .firstOrNull { method ->
                    method.name == ColorOsTargets.LAUNCHER_MULTI_TRIGGER_BUILD_ENTRY &&
                        method.parameterTypes.size == 2
                }
                ?.parameterTypes
                ?.firstOrNull()

    private fun resolveOption(
        selectionClass: Class<*>,
        fieldName: String,
        enumName: String,
        ordinal: Int,
    ): Any? {
        HostReflection.findField(selectionClass, fieldName)?.let { field ->
            val value = runCatching { field.get(null) }.getOrNull()
            if (selectionClass.isInstance(value)) return value
        }
        for (field in selectionClass.declaredFields) {
            if (!Modifier.isStatic(field.modifiers) || field.type != selectionClass) continue
            val value = runCatching { field.get(null) }.getOrNull() ?: continue
            if ((value as? Enum<*>)?.name == enumName) return value
        }
        val valuesMethod =
            selectionClass.declaredMethods.firstOrNull { method ->
                method.name == "values" &&
                    method.parameterCount == 0 &&
                    method.returnType.isArray
            } ?: return null
        val values = runCatching { valuesMethod.invoke(null) as? Array<*> }.getOrNull()
            ?: return null
        return values.getOrNull(ordinal)
    }

    private fun looksLikeController(type: Class<*>): Boolean {
        val selection = selectionType ?: return false
        return type.declaredMethods.any { method ->
            method.name == ColorOsTargets.LAUNCHER_CONTROLLER_IS_SUPPORTED &&
                method.parameterCount == 1 &&
                method.parameterTypes[0] == selection &&
                method.returnType == Boolean::class.javaPrimitiveType
        }
    }

    private fun looksLikeBackground(type: Class<*>): Boolean =
        !type.name.startsWith("android.") &&
            !type.name.startsWith("java.") &&
            type.declaredMethods.any { method ->
                method.name == ColorOsTargets.LAUNCHER_BACKGROUND_ON_DRAW &&
                    method.parameterCount == 1
            } &&
            type.declaredFields.any { member ->
                List::class.java.isAssignableFrom(member.type)
            }

    private fun findControllerField(panelType: Class<*>): Field? =
        panelType.declaredFields.firstOrNull { field -> looksLikeController(field.type) }
            ?.also { field -> field.accessible() }

    private fun findBackgroundField(panelType: Class<*>): Field? =
        panelType.declaredFields.firstOrNull { field ->
            field.type != panelType && looksLikeBackground(field.type)
        }?.also { field -> field.accessible() }

    private fun findFieldByType(
        type: Class<*>,
        predicate: (Class<*>) -> Boolean,
    ): Field? =
        type.declaredFields.firstOrNull { field -> predicate(field.type) }
            ?.also { field -> field.accessible() }

    private fun RectF.copyFrom(source: RectF): Boolean {
        if (this == source) return false
        set(source)
        return true
    }

    private fun isSplit(value: Any?): Boolean = value != null && value === splitOption

    private fun Field.accessible(): Field {
        runCatching { isAccessible = true }.fold({}, {})
        return this
    }

    private fun logFailure(message: String, error: Throwable) {
        if (failureLogged.compareAndSet(false, true)) {
            OEnhanceLog.w(message, error)
        }
    }

    private companion object {
        const val SPLIT_WINDOW_ORDINAL = 1
        const val FLOAT_WINDOW_ORDINAL = 2
        const val CAPSULE_ORDINAL = 3
        const val AXIS_COLUMN_MASK = 0x0F
        const val AXIS_ROW_MASK = 0xF0
        const val AXIS_TRIGGER_ROW = 0x30
    }
}
