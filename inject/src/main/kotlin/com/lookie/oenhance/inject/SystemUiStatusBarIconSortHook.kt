package com.lookie.oenhance.inject

import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import com.highcapable.yukihookapi.hook.xposed.channel.data.ChannelData
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.StatusBarVisibleIconsWire
import com.lookie.oenhance.contract.orderStatusBarIconSlots
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.Collections
import java.util.IdentityHashMap
import java.util.Optional
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.lang.reflect.Array as ReflectArray

private const val STATUS_BAR_ICON_LIST_CLASS =
    "com.android.systemui.statusbar.phone.ui.StatusBarIconList"
private const val STATUS_BAR_ICON_CONTROLLER_CLASS =
    "com.android.systemui.statusbar.phone.ui.StatusBarIconControllerImpl"
private const val STATUS_ICON_CONTAINER_CLASS =
    "com.android.systemui.statusbar.phone.StatusIconContainer"
private const val STATUS_BAR_ICON_LIST_FIELD = "mStatusBarIconList"
private const val STATUS_BAR_SLOTS_FIELD = "mSlots"
private const val STATUS_BAR_VIEW_STATE_TAG = "status_bar_view_state_tag"
private const val BATTERY_SLOT = "battery"
private const val VIEW_STATE_X_TRANSLATION_FIELD = "mXTranslation"

internal class SystemUiStatusBarIconSortHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.STATUS_BAR_ICON_SORT)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val baselines =
        Collections.synchronizedMap(WeakHashMap<Any, List<String>>())
    private val seenLists =
        Collections.newSetFromMap(WeakHashMap<Any, Boolean>())
    private val controllers =
        Collections.newSetFromMap(WeakHashMap<Any, Boolean>())
    private val slotNameMethods = ConcurrentHashMap<Class<*>, Method>()
    private val viewSlotMethods = ConcurrentHashMap<Class<*>, Method>()
    private val groupFields = ConcurrentHashMap<Class<*>, Field>()
    private val ignoredSlotsFields =
        ConcurrentHashMap<Class<*>, Optional<Field>>()
    private val ignoredSlotMethods =
        ConcurrentHashMap<String, Optional<Method>>()
    private val iconVisibleMethods =
        ConcurrentHashMap<Class<*>, Optional<Method>>()
    private val iconBlockedMethods =
        ConcurrentHashMap<Class<*>, Optional<Method>>()
    private val iconVisibleStateMethods =
        ConcurrentHashMap<Class<*>, Optional<Method>>()
    private val stateXTranslationFields =
        ConcurrentHashMap<Class<*>, Optional<Field>>()
    private val containers =
        Collections.newSetFromMap(WeakHashMap<ViewGroup, Boolean>())
    private val containerVisibleSlots =
        Collections.synchronizedMap(
            WeakHashMap<ViewGroup, List<String>>(),
        )
    private val containerAttachListeners =
        Collections.synchronizedMap(
            WeakHashMap<ViewGroup, View.OnAttachStateChangeListener>(),
        )
    private val moduleIgnoredSlots =
        Collections.synchronizedMap(
            WeakHashMap<ViewGroup, MutableSet<String>>(),
        )
    private val systemIgnoredSlots =
        Collections.synchronizedMap(
            WeakHashMap<ViewGroup, MutableSet<String>>(),
        )
    private val moduleIgnoredMutation = ThreadLocal<Boolean>()
    private val getViewIndexReentry = ThreadLocal<Boolean>()
    private val moduleHiddenBatteries =
        Collections.synchronizedSet(
            Collections.newSetFromMap(WeakHashMap<View, Boolean>()),
        )
    private val preDrawListeners =
        Collections.synchronizedMap(
            WeakHashMap<ViewGroup, ViewTreeObserver.OnPreDrawListener>(),
        )
    private val failureLogged = AtomicBoolean(false)
    private val appliedLogged = AtomicBoolean(false)
    private val viewOrderLogged = AtomicBoolean(false)
    private val visibleSlotsResponderInstalled = AtomicBoolean(false)

    @Volatile private var disposed = false
    @Volatile private var forceNative = false
    @Volatile private var currentSettings: EnhancementSettings? = null
    @Volatile private var appliedVisualOrder: String? = null
    @Volatile private var slotsField: Field? = null
    @Volatile private var iconGroupsField: Field? = null
    @Volatile private var containerUpdateStatesMethod: Method? = null
    @Volatile private var stateTagId: Int = 0
    @Volatile private var lastVisibleSlots: List<String> = emptyList()
    @Volatile private var lastPublishedVisibleSlots: List<String>? = null

    override fun onHookHost() {
        disposed = false
        forceNative = false
        failureLogged.set(false)
        appliedLogged.set(false)
        viewOrderLogged.set(false)
        appliedVisualOrder = null
        synchronized(containerVisibleSlots) { containerVisibleSlots.clear() }
        currentSettings = session.snapshot()
        installVisibleSlotsResponder()
        val listClass =
            runCatching { hostLoader.loadClass(STATUS_BAR_ICON_LIST_CLASS) }
                .onFailure { error ->
                    OEnhanceLog.w("未找到 SystemUI 状态栏图标列表", error)
                }
                .getOrNull()
                ?: return
        val field = HostReflection.findField(listClass, STATUS_BAR_SLOTS_FIELD)
        if (field == null) {
            OEnhanceLog.w("未找到 SystemUI 状态栏图标槽位字段")
            return
        }
        slotsField = field
        val constructor =
            runCatching {
                    listClass.declaredConstructors.firstOrNull { candidate ->
                        candidate.parameterTypes.size == 1 &&
                            candidate.parameterTypes[0] ==
                            Array<String>::class.java
                    }
                }
                .getOrNull()
        if (constructor == null) {
            OEnhanceLog.w("未找到 SystemUI 状态栏图标列表构造器")
        } else {
            hookConstructor(constructor).intercept { param ->
                val names =
                    (param.args.getOrNull(0) as? Array<*>)
                        ?.mapNotNull { item -> item as? String }
                        .orEmpty()
                val result = param.callOriginal()
                val instance = param.instanceOrNull<Any>()
                if (instance != null) {
                    register(instance, names)
                    runCatching { sortList(instance, session.snapshot()) }
                        .onFailure(::logFailureOnce)
                }
                result
            }
        }
        val getViewIndex =
            HostReflection.findMethod(
                listClass,
                "getViewIndex",
                parameterCount = 2,
            ) { method ->
                method.parameterTypes[0] == Int::class.javaPrimitiveType &&
                    method.parameterTypes[1] == String::class.java
            }
        if (getViewIndex == null) {
            OEnhanceLog.w("未找到 SystemUI 状态栏图标下标入口")
        } else {
            hookMethod(getViewIndex).intercept { param ->
                if (getViewIndexReentry.get() == true) return@intercept param.callOriginal()
                val instance = param.instanceOrNull<Any>()
                    ?: return@intercept param.callOriginal()
                val before =
                    runCatching {
                            sortList(instance, session.snapshot())
                            slotNames(instance)
                        }
                        .onFailure(::logFailureOnce)
                        .getOrNull()
                val result = param.callOriginal()
                if (before != null) {
                    val after =
                        runCatching { slotNames(instance) }
                            .onFailure(::logFailureOnce)
                            .getOrNull()
                    if (after != null && after != before) {
                        runCatching {
                                absorbInsertedSlots(instance, after)
                                sortList(instance, session.snapshot())
                            }
                            .onFailure(::logFailureOnce)
                        getViewIndexReentry.set(true)
                        try {
                            return@intercept param.callOriginal()
                        } finally {
                            getViewIndexReentry.remove()
                        }
                    }
                }
                result
            }
        }
        val controllerClass =
            runCatching { hostLoader.loadClass(STATUS_BAR_ICON_CONTROLLER_CLASS) }
                .onFailure { error ->
                    OEnhanceLog.w("未找到 SystemUI 状态栏图标控制器", error)
                }
                .getOrNull()
        if (controllerClass != null) {
            val controllerConstructor =
                controllerClass.declaredConstructors.firstOrNull { constructor ->
                    constructor.parameterTypes.isNotEmpty()
                }
            if (controllerConstructor == null) {
                OEnhanceLog.w("未找到 SystemUI 状态栏图标控制器构造器")
            } else {
                hookConstructor(controllerConstructor).intercept { param ->
                    val result = param.callOriginal()
                    param.instanceOrNull<Any>()?.let(::registerController)
                    result
                }
            }
            val addIconGroup =
                HostReflection.findMethod(controllerClass, "addIconGroup", 1)
            if (addIconGroup != null) {
                hookMethod(addIconGroup).intercept { param ->
                    val result = param.callOriginal()
                    param.instanceOrNull<Any>()?.let { controller ->
                        runCatching { reorderControllerGroups(controller) }
                            .onFailure(::logFailureOnce)
                    }
                    result
                }
            } else {
                OEnhanceLog.w("未找到 SystemUI 状态栏图标组入口")
            }
            val onTuningChanged =
                HostReflection.findMethod(controllerClass, "onTuningChanged", 2)
            if (onTuningChanged != null) {
                hookMethod(onTuningChanged).intercept { param ->
                    val result = param.callOriginal()
                    val controller = param.instanceOrNull<Any>()
                    if (
                        controller != null &&
                            param.args.getOrNull(0) == "icon_blacklist"
                    ) {
                        runCatching {
                            refreshContainers()
                        }.onFailure(::logFailureOnce)
                    }
                    result
                }
            } else {
                OEnhanceLog.w("未找到 SystemUI 图标隐藏设置入口")
            }
        }
        val containerClass =
            runCatching { hostLoader.loadClass(STATUS_ICON_CONTAINER_CLASS) }
                .onFailure { error ->
                    OEnhanceLog.w("未找到 SystemUI 状态栏图标容器", error)
                }
                .getOrNull()
        if (containerClass != null) {
            val updateStates =
                HostReflection.findMethod(containerClass, "updateStates", 0)
            if (updateStates == null) {
                OEnhanceLog.w("未找到 SystemUI 状态栏图标容器刷新入口")
            } else {
                containerUpdateStatesMethod = updateStates
                hookMethod(updateStates).intercept { param ->
                    val result = param.callOriginal()
                    val container = param.instanceOrNull<ViewGroup>()
                    if (container != null) {
                        runCatching {
                                registerContainer(container)
                                applyVisualOrder(container)
                            }
                            .onFailure(::logFailureOnce)
                    }
                    result
                }
            }
            hookIgnoredSlotMethod(containerClass, "addIgnoredSlot")
            hookIgnoredSlotMethod(containerClass, "removeIgnoredSlot")
            hookIgnoredSlotListMethod(containerClass, "addIgnoredSlots")
            hookIgnoredSlotListMethod(containerClass, "removeIgnoredSlots")
        }
        postOnMain {
            if (disposed) return@postOnMain
            applyToKnownLists(currentSettings ?: session.refresh())
            probeController(0)
        }
        OEnhanceLog.i("状态栏图标排序 Hook 安装完成")
    }

    override fun onSettingsChanged(
        previous: EnhancementSettings?,
        current: EnhancementSettings,
    ) {
        postOnMain {
            if (disposed) return@postOnMain
            currentSettings = current
            val settings = current
            applyToKnownLists(settings)
        }
    }

    override fun restoreNativeState() {
        postOnMain {
            currentSettings = null
            forceNative = true
            restoreKnownLists()
            forceNative = false
            OEnhanceLog.i("状态栏图标已恢复系统原生顺序")
        }
    }

    override fun onDispose() {
        disposed = true
        postOnMain(force = true) {
            forceNative = true
            restoreKnownLists()
            removePreDrawListeners()
            synchronized(containerVisibleSlots) { containerVisibleSlots.clear() }
            forceNative = false
        }
    }

    private fun applyToKnownLists(settings: EnhancementSettings) {
        ensureController()
        val lists =
            buildList {
                synchronized(seenLists) { addAll(seenLists) }
            }
        lists.forEach { list ->
            runCatching { sortList(list, settings) }.onFailure(::logFailureOnce)
        }
        val knownControllers =
            buildList {
                synchronized(controllers) { addAll(controllers) }
            }
        knownControllers.forEach { controller ->
            runCatching { reorderControllerGroups(controller) }
                .onFailure(::logFailureOnce)
        }
        refreshContainers()
    }

    private fun restoreKnownLists() {
        val lists =
            buildList {
                synchronized(seenLists) { addAll(seenLists) }
            }
        lists.forEach { list ->
            runCatching { sortList(list, null) }.onFailure(::logFailureOnce)
        }
        val knownControllers =
            buildList {
                synchronized(controllers) { addAll(controllers) }
            }
        knownControllers.forEach { controller ->
            runCatching { reorderControllerGroups(controller) }
                .onFailure(::logFailureOnce)
        }
        resetContainers()
    }

    private fun registerList(list: Any) {
        register(list, slotNames(list))
    }

    private fun registerController(controller: Any) {
        synchronized(controllers) { controllers.add(controller) }
        iconGroupsField =
            HostReflection.findField(controller.javaClass, "mIconGroups")
        val list =
            runCatching {
                    HostReflection.findField(
                        controller.javaClass,
                        STATUS_BAR_ICON_LIST_FIELD,
                    )?.get(controller)
                }
                .onFailure(::logFailureOnce)
                .getOrNull()
                ?: return
        registerList(list)
        runCatching { sortList(list, session.snapshot()) }
            .onFailure(::logFailureOnce)
        OEnhanceLog.i("状态栏图标控制器已捕获：${controller.javaClass.simpleName}")
    }

    private fun ensureController(): Boolean {
        val existing =
            synchronized(controllers) {
                controllers.isNotEmpty()
            }
        if (existing) return true
        val controller = findControllerFromDependency() ?: return false
        registerController(controller)
        runCatching { reorderControllerGroups(controller) }
            .onFailure(::logFailureOnce)
        return true
    }

    private fun probeController(attempt: Int) {
        if (disposed || attempt > 20) return
        if (ensureController()) return
        mainHandler.postDelayed(
            {
                if (disposed) return@postDelayed
                probeController(attempt + 1)
            },
            CONTROLLER_PROBE_INTERVAL_MILLIS,
        )
    }

    private fun findControllerFromDependency(): Any? {
        val instanceClass =
            runCatching {
                    hostLoader.loadClass(
                        "com.android.systemui.statusbar.OplusStatusBarDependencyInstance",
                    )
                }
                .getOrNull()
                ?: return null
        val instance =
            runCatching { instanceClass.getField("INSTANCE").get(null) }
                .getOrNull()
                ?: return null
        val dependency =
            runCatching {
                    instanceClass
                        .getMethod("getOplusStatusBarDependencyEx")
                        .invoke(instance)
                }
                .getOrNull()
                ?: return null
        val controllerEx =
            runCatching {
                    dependency.javaClass
                        .getMethod("getOplusStatusBarIconControllerEx")
                        .invoke(dependency)
                }
                .getOrNull()
                ?: return null
        val lazy =
            runCatching {
                    HostReflection.findField(
                        controllerEx.javaClass,
                        "statusBarIconController",
                    )?.get(controllerEx)
                }
                .getOrNull()
                ?: return null
        return runCatching {
                lazy.javaClass.getMethod("get").invoke(lazy)
            }
            .getOrNull()
    }

    private fun register(
        list: Any,
        nativeNames: List<String>,
    ) {
        synchronized(seenLists) {
            seenLists.add(list)
        }
        synchronized(baselines) {
            if (!baselines.containsKey(list)) {
                baselines[list] = nativeNames.distinct()
            }
        }
    }

    private fun baseline(list: Any): List<String> =
        synchronized(baselines) {
            baselines.getOrPut(list) { slotNames(list) }
        }

    private fun absorbInsertedSlots(
        list: Any,
        after: List<String>,
    ) {
        val native = baseline(list)
        val nativeSet = native.toSet()
        val inserted = after.filterNot(nativeSet::contains)
        if (inserted.isNotEmpty()) {
            synchronized(baselines) {
                baselines[list] = (inserted + native).distinct()
            }
        }
    }

    private fun sortList(
        list: Any,
        settings: EnhancementSettings?,
    ): Boolean {
        val slots = mutableSlots(list) ?: return false
        val names = slotNames(slots)
        if (names.isEmpty()) return false
        val native = baseline(list)
        val configured =
            if (settings != null &&
                settings.isFeatureEnabled(
                    EnhancementFeature.STATUS_BAR_ICON_SORT,
                )
            ) {
                settings.statusBarIconOrder
            } else {
                emptyList()
            }
        val reference = if (configured.isEmpty()) native else configured
        val desired = orderStatusBarIconSlots(names, reference)
        if (names == desired) return false
        val byName = LinkedHashMap<String, ArrayDeque<Any>>()
        slots.forEach { slot ->
            byName.getOrPut(slotName(slot)) { ArrayDeque() }.addLast(slot)
        }
        val reordered = ArrayList<Any>(slots.size)
        desired.forEach { name ->
            byName[name]?.removeFirstOrNull()?.let(reordered::add)
        }
        val placed = Collections.newSetFromMap(IdentityHashMap<Any, Boolean>())
        placed.addAll(reordered)
        slots.forEach { slot ->
            if (placed.add(slot)) reordered.add(slot)
        }
        if (reordered.size != slots.size) return false
        slots.clear()
        slots.addAll(reordered)
        if (settings != null && appliedLogged.compareAndSet(false, true)) {
            OEnhanceLog.i("状态栏图标顺序已应用：$desired")
        }
        return true
    }

    @Suppress("UNCHECKED_CAST")
    private fun mutableSlots(list: Any): MutableList<Any>? =
        runCatching {
                (slotsField?.get(list) as? MutableList<*>)
                    ?.let { slots -> slots as MutableList<Any> }
            }
            .getOrNull()

    private fun slotNames(list: Any): List<String> =
        mutableSlots(list).orEmpty().map(::slotName)

    private fun slotNames(slots: List<Any>): List<String> =
        slots.map(::slotName)

    private fun slotName(slot: Any): String {
        val method =
            slotNameMethods.getOrPut(slot.javaClass) {
                HostReflection.findMethod(slot.javaClass, "getName", 0)
                    ?: error("状态栏槽位缺少 getName()")
            }
        return method.invoke(slot) as? String
            ?: error("状态栏槽位名称为空")
    }

    private fun reorderControllerGroups(controller: Any) {
        val list =
            runCatching {
                    HostReflection.findField(
                        controller.javaClass,
                        STATUS_BAR_ICON_LIST_FIELD,
                    )?.get(controller)
                }
                .getOrNull()
                ?: return
        val order =
            slotNames(list)
                .withIndex()
                .associate { (index, name) -> name to index }
        if (order.isEmpty()) return
        val field =
            iconGroupsField
                ?: HostReflection.findField(controller.javaClass, "mIconGroups")
                    ?.also { iconGroupsField = it }
                ?: return
        val groups =
            runCatching { field.get(controller) as? List<*> }
                .getOrNull()
                .orEmpty()
        var changed = false
        groups.forEach { manager ->
            val viewGroup = groupView(manager ?: return@forEach) ?: return@forEach
            if (viewGroup.javaClass.name == STATUS_ICON_CONTAINER_CLASS) {
                registerContainer(viewGroup)
            }
            if (reorderGroup(viewGroup, order)) changed = true
        }
        if (changed && viewOrderLogged.compareAndSet(false, true)) {
            OEnhanceLog.i("状态栏图标视图顺序已同步")
        }
    }

    private fun groupView(manager: Any): ViewGroup? {
        val type = manager.javaClass
        val field =
            groupFields[type]
                ?: HostReflection.findField(type, "mGroup")?.also {
                    groupFields[type] = it
                }
                ?: return null
        return runCatching { field.get(manager) as? ViewGroup }.getOrNull()
    }

    private fun reorderGroup(
        group: ViewGroup,
        order: Map<String, Int>,
    ): Boolean {
        val count = group.childCount
        if (count <= 1) return false
        val children = ArrayList<View>(count)
        val ranks = IntArray(count)
        for (index in 0 until count) {
            val child = group.getChildAt(index) ?: return false
            children += child
            ranks[index] = viewSlotName(child)?.let(order::get) ?: Int.MAX_VALUE
        }
        val sorted =
            (0 until count).sortedWith(
                compareBy<Int>({ ranks[it] }, { it }),
            )
        if (sorted.indices.all { sorted[it] == it }) return false
        val childrenArray =
            runCatching {
                    HostReflection.findField(ViewGroup::class.java, "mChildren")
                        ?.get(group)
                }
                .getOrNull()
        if (childrenArray != null &&
            ReflectArray.getLength(childrenArray) >= count
        ) {
            for (index in 0 until count) {
                ReflectArray.set(childrenArray, index, children[sorted[index]])
            }
            group.requestLayout()
            group.invalidate()
            return true
        }
        group.removeAllViews()
        sorted.forEach { index -> group.addView(children[index]) }
        group.requestLayout()
        group.invalidate()
        return true
    }

    private fun viewSlotName(view: View): String? {
        val type = view.javaClass
        val method =
            viewSlotMethods[type]
                ?: HostReflection.findMethod(type, "getSlot", 0)?.also {
                    viewSlotMethods[type] = it
                }
                ?: return null
        return runCatching { method.invoke(view) as? String }.getOrNull()
    }

    private fun registerContainer(container: ViewGroup) {
        synchronized(containers) { containers.add(container) }
        synchronized(systemIgnoredSlots) {
            if (!systemIgnoredSlots.containsKey(container)) {
                val current = readIgnoredSlots(container).orEmpty()
                val moduleOwned =
                    synchronized(moduleIgnoredSlots) {
                        moduleIgnoredSlots[container]?.toSet().orEmpty()
                    }
                systemIgnoredSlots[container] =
                    (current - moduleOwned).toMutableSet()
            }
        }
        if (preDrawListeners.containsKey(container)) return
        val listener =
            ViewTreeObserver.OnPreDrawListener {
                if (!disposed) {
                    runCatching { applyVisualOrder(container) }
                        .onFailure(::logFailureOnce)
                }
                true
            }
        preDrawListeners[container] = listener
        container.viewTreeObserver.addOnPreDrawListener(listener)
        if (!containerAttachListeners.containsKey(container)) {
            val attachListener =
                object : View.OnAttachStateChangeListener {
                    override fun onViewAttachedToWindow(view: View) = Unit

                    override fun onViewDetachedFromWindow(view: View) {
                        removeContainerVisibleSlots(container)
                    }
                }
            containerAttachListeners[container] = attachListener
            container.addOnAttachStateChangeListener(attachListener)
        }
    }

    private fun refreshContainers() {
        val snapshot =
            synchronized(containers) {
                containers.toList()
            }
        val updateStates = containerUpdateStatesMethod
        snapshot.forEach { container ->
            if (updateStates != null) {
                runCatching { updateStates.invoke(container) }
                    .onFailure(::logFailureOnce)
            }
            runCatching { applyVisualOrder(container) }
                .onFailure(::logFailureOnce)
        }
    }

    private fun resetContainers() {
        val snapshot =
            synchronized(containers) {
                containers.toList()
            }
        snapshot.forEach { container ->
            runCatching { applyVisualOrder(container) }
                .onFailure(::logFailureOnce)
        }
        appliedVisualOrder = null
    }

    private fun removePreDrawListeners() {
        val snapshot =
            synchronized(preDrawListeners) {
                preDrawListeners.entries.map { it.key to it.value }
            }
        snapshot.forEach { (container, listener) ->
            runCatching {
                    val observer = container.viewTreeObserver
                    if (observer.isAlive) {
                        observer.removeOnPreDrawListener(listener)
                    }
                }
                .onFailure(::logFailureOnce)
        }
        preDrawListeners.clear()
    }

    private fun applyVisualOrder(container: ViewGroup) {
        val settings = currentSettings
        val featureEnabled =
            !forceNative &&
                settings != null &&
                settings.isFeatureEnabled(EnhancementFeature.STATUS_BAR_ICON_SORT)
        val hiddenSlots =
            if (featureEnabled) {
                settings.statusBarIconHiddenSlots
            } else {
                emptySet()
            }
        val parent = container.parent as? ViewGroup
        val battery = parent?.let(::findBattery)
        syncIgnoredSlots(container, hiddenSlots)
        if (battery != null) {
            syncBatteryVisibility(battery, BATTERY_SLOT in hiddenSlots)
        }
        val defaultVisibleSlots =
            collectDefaultVisibleSlots(container, battery, hiddenSlots)
        updateContainerVisibleSlots(
            container = container,
            slots =
                orderStatusBarIconSlots(
                    defaultVisibleSlots,
                    settings?.statusBarIconOrder.orEmpty(),
                ),
        )
        if (!featureEnabled) {
            appliedVisualOrder = null
            restoreContainer(container, battery)
            return
        }
        if (battery == null) return
        val batteryHidden = BATTERY_SLOT in hiddenSlots
        if (!batteryHidden && battery.width <= 0) return
        val tagId = ensureStateTagId(container)
        if (tagId == 0) return
        val visibleViews = ArrayList<View>()
        val visibleSlots = ArrayList<String>()
        for (index in 0 until container.childCount) {
            val child = container.getChildAt(index) ?: continue
            val slot = viewSlotName(child) ?: continue
            if (slot in hiddenSlots) continue
            if (!isVisibleIcon(child)) continue
            visibleViews += child
            visibleSlots += slot
        }
        if (visibleViews.isEmpty()) {
            restoreContainer(container, battery, tagId)
            return
        }
        val viewsBySlot = LinkedHashMap<String, ArrayDeque<View>>()
        visibleViews.forEachIndexed { index, view ->
            viewsBySlot.getOrPut(visibleSlots[index]) { ArrayDeque() }
                .addLast(view)
        }
        val desiredSlots =
            orderStatusBarIconSlots(
                if (batteryHidden) {
                    visibleSlots.distinct()
                } else {
                    visibleSlots.distinct() + BATTERY_SLOT
                },
                settings.statusBarIconOrder,
            )
        val targetItems = ArrayList<Any>(visibleViews.size + 1)
        desiredSlots.forEach { slot ->
            if (slot == BATTERY_SLOT) {
                targetItems += battery
            } else {
                viewsBySlot[slot]?.let { views ->
                    while (views.isNotEmpty()) {
                        targetItems += views.removeFirst()
                    }
                }
            }
        }
        viewsBySlot.values.forEach { views ->
            while (views.isNotEmpty()) {
                targetItems += views.removeFirst()
            }
        }
        val nativeLefts = IdentityHashMap<View, Float>()
        val cellWidths = IdentityHashMap<View, Float>()
        visibleViews.forEach { view ->
            val left = nativeLeft(container, view, tagId) ?: return
            nativeLefts[view] = left
            cellWidths[view] =
                (view.width + view.paddingStart + view.paddingEnd).toFloat()
        }
        val spanLeft = nativeLefts.values.minOrNull() ?: return
        if (batteryHidden) {
            var cursor = spanLeft
            targetItems.forEach { item ->
                val view = item as View
                setTranslationIfNeeded(
                    view,
                    cursor - container.left - view.left,
                )
                cursor += cellWidths.getValue(view)
            }
        } else {
            val iconGroupRight =
                visibleViews.maxOf { view ->
                    nativeLefts.getValue(view) + cellWidths.getValue(view)
                }
            val gap =
                (battery.left - iconGroupRight).coerceAtLeast(0f)
            val totalWidth =
                cellWidths.values.sum() + gap + battery.width
            val spanRight = (battery.left + battery.width).toFloat()
            val start =
                spanLeft +
                    (spanRight - spanLeft - totalWidth).coerceAtLeast(0f)
            var cursor = start
            targetItems.forEach { item ->
                if (item === battery) {
                    cursor += gap
                    setTranslationIfNeeded(battery, cursor - battery.left)
                    cursor += battery.width
                } else {
                    val view = item as View
                    setTranslationIfNeeded(
                        view,
                        cursor - container.left - view.left,
                    )
                    cursor += cellWidths.getValue(view)
                }
            }
        }
        val signature =
            targetItems.joinToString("|") { item ->
                if (item === battery) {
                    BATTERY_SLOT
                } else {
                    val view = item as View
                    viewSlotName(view) ?: view.javaClass.simpleName
                }
            }
        if (appliedVisualOrder != signature) {
            appliedVisualOrder = signature
            OEnhanceLog.i(
                "状态栏图标视觉顺序已同步：$signature",
            )
        }
    }

    private fun restoreContainer(
        container: ViewGroup,
        battery: View? = null,
        tagId: Int = 0,
    ) {
        val resolvedTagId =
            if (tagId != 0) tagId else ensureStateTagId(container)
        val resolvedBattery =
            battery ?: (container.parent as? ViewGroup)?.let(::findBattery)
        resolvedBattery?.let {
            setTranslationIfNeeded(it, 0f)
        }
        if (resolvedTagId == 0) return
        for (index in 0 until container.childCount) {
            val child = container.getChildAt(index) ?: continue
            val native = nativeTranslation(child, resolvedTagId) ?: continue
            setTranslationIfNeeded(child, native)
        }
    }

    private fun findBattery(parent: ViewGroup): View? {
        for (index in 0 until parent.childCount) {
            val child = parent.getChildAt(index) ?: continue
            if (child.javaClass.name.contains("StatBatteryMeterView")) {
                return child
            }
            if (child.id == 0) continue
            val resourceName =
                runCatching {
                        child.resources.getResourceEntryName(child.id)
                    }
                    .getOrNull()
            if (resourceName == "battery") return child
        }
        return null
    }

    private fun isVisibleIcon(view: View): Boolean {
        if (invokeBooleanMethod(view, "isIconVisible", iconVisibleMethods) != true) {
            return false
        }
        if (invokeBooleanMethod(view, "isIconBlocked", iconBlockedMethods) == true) {
            return false
        }
        return invokeIntMethod(view, "getVisibleState", iconVisibleStateMethods) == 0
    }

    private fun invokeBooleanMethod(
        view: View,
        name: String,
        cache: ConcurrentHashMap<Class<*>, Optional<Method>>,
    ): Boolean? {
        val method =
            cache.getOrPut(view.javaClass) {
                    Optional.ofNullable(
                        HostReflection.findMethod(view.javaClass, name, 0),
                    )
                }
                .orElse(null)
                ?: return null
        return runCatching { method.invoke(view) as? Boolean }.getOrNull()
    }

    private fun invokeIntMethod(
        view: View,
        name: String,
        cache: ConcurrentHashMap<Class<*>, Optional<Method>>,
    ): Int? {
        val method =
            cache.getOrPut(view.javaClass) {
                    Optional.ofNullable(
                        HostReflection.findMethod(view.javaClass, name, 0),
                    )
                }
                .orElse(null)
                ?: return null
        return runCatching {
                (method.invoke(view) as? Number)?.toInt()
            }
            .getOrNull()
    }

    private fun desiredHiddenSlots(): Set<String> {
        if (forceNative) return emptySet()
        val settings = currentSettings ?: return emptySet()
        if (
            !settings.isFeatureEnabled(EnhancementFeature.STATUS_BAR_ICON_SORT)
        ) {
            return emptySet()
        }
        return settings.statusBarIconHiddenSlots
    }

    private fun syncIgnoredSlots(
        container: ViewGroup,
        hiddenSlots: Set<String>,
    ) {
        val added = moduleIgnoredOf(container)
        val system = systemIgnoredOf(container)
        val currentAdded =
            synchronized(moduleIgnoredSlots) { added.toList() }
        val currentSystem =
            synchronized(systemIgnoredSlots) { system.toSet() }
        currentAdded.forEach { slot ->
            if (slot !in hiddenSlots) {
                synchronized(moduleIgnoredSlots) { added.remove(slot) }
                if (slot !in currentSystem) {
                    invokeIgnoredSlotMethod(
                        container,
                        "removeIgnoredSlot",
                        slot,
                    )
                }
            }
        }
        hiddenSlots.forEach { slot ->
            val firstTime =
                synchronized(moduleIgnoredSlots) { added.add(slot) }
            if (firstTime && slot !in currentSystem) {
                invokeIgnoredSlotMethod(container, "addIgnoredSlot", slot)
            }
        }
    }

    private fun reapplyIgnoredSlots(container: ViewGroup) {
        val hidden = desiredHiddenSlots()
        val added = moduleIgnoredOf(container)
        val system = systemIgnoredOf(container)
        val toAdd =
            synchronized(moduleIgnoredSlots) { added.toList() }
                .filter { slot ->
                    slot in hidden &&
                        synchronized(systemIgnoredSlots) {
                            slot !in system
                        }
                }
        toAdd.forEach { slot ->
            invokeIgnoredSlotMethod(container, "addIgnoredSlot", slot)
        }
    }

    private fun moduleIgnoredOf(container: ViewGroup): MutableSet<String> =
        synchronized(moduleIgnoredSlots) {
            moduleIgnoredSlots.getOrPut(container) { LinkedHashSet() }
        }

    private fun systemIgnoredOf(container: ViewGroup): MutableSet<String> =
        synchronized(systemIgnoredSlots) {
            systemIgnoredSlots.getOrPut(container) { LinkedHashSet() }
        }

    private fun hookIgnoredSlotMethod(
        containerClass: Class<*>,
        name: String,
    ) {
        val method =
            HostReflection.findMethod(containerClass, name, 1) ?: return
        val ignored = name.startsWith("add")
        hookMethod(method).intercept { param ->
            val result = param.callOriginal()
            val container = param.instanceOrNull<ViewGroup>()
            val slot = param.args.getOrNull(0) as? String
            if (
                container != null &&
                    slot != null &&
                    moduleIgnoredMutation.get() != true
            ) {
                runCatching {
                        rememberSystemIgnoredSlots(
                            container,
                            listOf(slot),
                            ignored,
                        )
                        if (!ignored) reapplyIgnoredSlots(container)
                    }
                    .onFailure(::logFailureOnce)
            }
            result
        }
    }

    private fun hookIgnoredSlotListMethod(
        containerClass: Class<*>,
        name: String,
    ) {
        val method =
            HostReflection.findMethod(containerClass, name, 1) ?: return
        val ignored = name.startsWith("add")
        hookMethod(method).intercept { param ->
            val result = param.callOriginal()
            val container = param.instanceOrNull<ViewGroup>()
            val slots =
                (param.args.getOrNull(0) as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
            if (
                container != null &&
                    slots.isNotEmpty() &&
                    moduleIgnoredMutation.get() != true
            ) {
                runCatching {
                        rememberSystemIgnoredSlots(container, slots, ignored)
                        if (!ignored) reapplyIgnoredSlots(container)
                    }
                    .onFailure(::logFailureOnce)
            }
            result
        }
    }

    private fun rememberSystemIgnoredSlots(
        container: ViewGroup,
        slots: List<String>,
        ignored: Boolean,
    ) {
        val system = systemIgnoredOf(container)
        synchronized(systemIgnoredSlots) {
            if (ignored) {
                system.addAll(slots)
            } else {
                system.removeAll(slots.toSet())
            }
        }
    }

    private fun invokeIgnoredSlotMethod(
        container: ViewGroup,
        name: String,
        slot: String,
    ) {
        val method =
            ignoredSlotMethods.getOrPut(name) {
                    Optional.ofNullable(
                        HostReflection.findMethod(
                            container.javaClass,
                            name,
                            1,
                        ),
                    )
                }
                .orElse(null)
                ?: return
        moduleIgnoredMutation.set(true)
        try {
            method.invoke(container, slot)
        } finally {
            moduleIgnoredMutation.set(false)
        }
    }

    private fun readIgnoredSlots(container: ViewGroup): Set<String>? {
        val field =
            ignoredSlotsFields.getOrPut(container.javaClass) {
                    Optional.ofNullable(
                        HostReflection.findField(
                            container.javaClass,
                            "mIgnoredSlots",
                        ),
                    )
                }
                .orElse(null)
                ?: return null
        return runCatching {
                (field.get(container) as? Collection<*>)
                    ?.filterIsInstance<String>()
                    ?.toSet()
            }
            .getOrNull()
    }

    private fun syncBatteryVisibility(
        battery: View,
        hidden: Boolean,
    ) {
        if (hidden) {
            if (battery.visibility != View.GONE) {
                battery.visibility = View.GONE
                moduleHiddenBatteries.add(battery)
            }
            setTranslationIfNeeded(battery, 0f)
        } else if (moduleHiddenBatteries.remove(battery)) {
            if (battery.visibility == View.GONE) {
                battery.visibility = View.VISIBLE
            }
        }
    }

    private fun collectDefaultVisibleSlots(
        container: ViewGroup,
        battery: View?,
        hiddenSlots: Set<String>,
    ): List<String> {
        val systemIgnored =
            synchronized(systemIgnoredSlots) {
                systemIgnoredOf(container).toSet()
            }
        val moduleIgnored =
            synchronized(moduleIgnoredSlots) {
                moduleIgnoredOf(container).toSet()
            }
        val slots = LinkedHashSet<String>()
        for (index in 0 until container.childCount) {
            val child = container.getChildAt(index) ?: continue
            val slot = viewSlotName(child) ?: continue
            if (invokeBooleanMethod(
                    child,
                    "isIconVisible",
                    iconVisibleMethods,
                ) != true
            ) {
                continue
            }
            if (invokeBooleanMethod(
                    child,
                    "isIconBlocked",
                    iconBlockedMethods,
                ) == true
            ) {
                continue
            }
            if (slot in systemIgnored) continue
            val moduleHides = slot in hiddenSlots || slot in moduleIgnored
            if (!moduleHides &&
                invokeIntMethod(
                    child,
                    "getVisibleState",
                    iconVisibleStateMethods,
                ) != 0
            ) {
                continue
            }
            slots += slot
        }
        if (battery != null) {
            val moduleHidesBattery =
                synchronized(moduleHiddenBatteries) {
                    battery in moduleHiddenBatteries
                }
            if (moduleHidesBattery || battery.visibility != View.GONE) {
                slots += BATTERY_SLOT
            }
        }
        return slots.toList()
    }

    private fun updateContainerVisibleSlots(
        container: ViewGroup,
        slots: List<String>,
    ) {
        val normalized =
            slots
                .map(String::trim)
                .filter(String::isNotEmpty)
                .distinct()
        val union =
            synchronized(containerVisibleSlots) {
                containerVisibleSlots[container] = normalized
                visibleSlotsUnionLocked()
            }
        publishVisibleSlots(union)
    }

    private fun removeContainerVisibleSlots(container: ViewGroup) {
        val union =
            synchronized(containerVisibleSlots) {
                containerVisibleSlots.remove(container)
                visibleSlotsUnionLocked()
            }
        if (!disposed) {
            publishVisibleSlots(union)
        }
    }

    private fun visibleSlotsUnionLocked(): List<String> {
        val knownContainers =
            synchronized(containers) {
                containers.toList()
            }
        val union = LinkedHashSet<String>()
        knownContainers.forEach { container ->
            containerVisibleSlots[container]?.let(union::addAll)
        }
        return union.toList()
    }

    private fun installVisibleSlotsResponder() {
        if (!visibleSlotsResponderInstalled.compareAndSet(false, true)) return
        dataChannel.wait<String>(StatusBarVisibleIconsWire.ACTION_REQUEST) {
            publishVisibleSlots(lastVisibleSlots, force = true)
        }
        OEnhanceLog.i("状态栏当前显示图标通道已注册")
    }

    private fun publishVisibleSlots(
        slots: List<String>,
        force: Boolean = false,
    ) {
        val normalized =
            slots
                .map(String::trim)
                .filter(String::isNotEmpty)
                .distinct()
        lastVisibleSlots = normalized
        if (!force && lastPublishedVisibleSlots == normalized) return
        runCatching {
                dataChannel.put(
                    ChannelData(
                        StatusBarVisibleIconsWire.RESPONSE_KEY,
                        StatusBarVisibleIconsWire.encode(normalized),
                    ),
                )
            }
            .onSuccess { lastPublishedVisibleSlots = normalized }
            .onFailure { error ->
                OEnhanceLog.w("状态栏当前显示图标同步失败", error)
            }
    }

    private fun nativeLeft(
        container: ViewGroup,
        view: View,
        tagId: Int,
    ): Float? {
        val translation = nativeTranslation(view, tagId) ?: return null
        return container.left + view.left + translation
    }

    private fun nativeTranslation(
        view: View,
        tagId: Int,
    ): Float? {
        val state = view.getTag(tagId) ?: return null
        val field =
            stateXTranslationFields.getOrPut(state.javaClass) {
                    Optional.ofNullable(
                        HostReflection.findField(
                            state.javaClass,
                            VIEW_STATE_X_TRANSLATION_FIELD,
                        ),
                    )
                }
                .orElse(null)
                ?: return null
        return runCatching { field.getFloat(state) }.getOrNull()
    }

    private fun ensureStateTagId(container: ViewGroup): Int {
        val existing = stateTagId
        if (existing != 0) return existing
        val resources = container.resources
        val packageName = container.context.packageName
        var id =
            resources.getIdentifier(
                STATUS_BAR_VIEW_STATE_TAG,
                "id",
                packageName,
            )
        if (id == 0 && packageName != "com.android.systemui") {
            id =
                resources.getIdentifier(
                    STATUS_BAR_VIEW_STATE_TAG,
                    "id",
                    "com.android.systemui",
                )
        }
        if (id == 0) {
            OEnhanceLog.w("未找到 SystemUI 状态栏图标状态标签")
        } else {
            stateTagId = id
        }
        return id
    }

    private fun setTranslationIfNeeded(
        view: View,
        translation: Float,
    ) {
        if (kotlin.math.abs(view.translationX - translation) > 0.01f) {
            view.translationX = translation
        }
    }

    private fun postOnMain(
        force: Boolean = false,
        block: () -> Unit,
    ) {
        val runnable =
            Runnable {
                if (disposed && !force) return@Runnable
                runCatching(block).onFailure(::logFailureOnce)
            }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runnable.run()
        } else {
            mainHandler.post(runnable)
        }
    }

    private fun logFailureOnce(error: Throwable) {
        if (failureLogged.compareAndSet(false, true)) {
            OEnhanceLog.w("状态栏图标排序 Hook 执行失败", error)
        }
    }

    private companion object {
        const val CONTROLLER_PROBE_INTERVAL_MILLIS = 500L
    }
}
