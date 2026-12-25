package com.lookie.oenhance.inject

import android.app.Activity
import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.ref.WeakReference
import java.lang.reflect.Method
import java.util.Collections
import java.util.WeakHashMap

internal class LauncherRecentAppDetailsHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.RECENT_APP_ICON_DETAILS)
    private val feature = EnhancementFeature.RECENT_APP_ICON_DETAILS
    private val iconListeners =
        Collections.synchronizedMap(
            WeakHashMap<View, WeakReference<RecentAppIconListener>>(),
        )
    private val dockIconListeners =
        Collections.synchronizedMap(
            WeakHashMap<View, WeakReference<DockAppIconLongClickListener>>(),
        )
    private val viewListenerSnapshots =
        Collections.synchronizedMap(WeakHashMap<View, ListenerSnapshot>())

    private data class ListenerSnapshot(
        val onClick: View.OnClickListener?,
        val onLongClick: View.OnLongClickListener?,
        val clickable: Boolean,
        val longClickable: Boolean,
    )

    private fun captureListenerSnapshot(view: View) {
        if (viewListenerSnapshots.containsKey(view)) return
        val info = HostReflection.readField(view, "mListenerInfo") ?: return
        viewListenerSnapshots[view] =
            ListenerSnapshot(
                onClick = HostReflection.readField(info, "mOnClickListener") as? View.OnClickListener,
                onLongClick =
                    HostReflection.readField(info, "mOnLongClickListener") as? View.OnLongClickListener,
                clickable = view.isClickable,
                longClickable = view.isLongClickable,
            )
    }

    private fun applyListenerSnapshot(view: View): Boolean {
        val snapshot = viewListenerSnapshots.remove(view) ?: return false
        runCatching {
                view.setOnClickListener(snapshot.onClick)
                view.setOnLongClickListener(snapshot.onLongClick)
                view.isClickable = snapshot.clickable
                view.isLongClickable = snapshot.longClickable
            }
            .onFailure { error ->
                OEnhanceLog.w("恢复最近任务图标原始监听失败", error)
            }
        return true
    }

    override fun onHookHost() {
        val headerClass =
            runCatching {
                    hostLoader.loadClass(ColorOsTargets.LAUNCHER_TASK_HEADER_VIEW)
                }
                .onFailure { error ->
                    OEnhanceLog.w("未找到最近任务卡片标题栏", error)
                }
                .getOrNull()
                ?: return
        val taskClass =
            runCatching { hostLoader.loadClass(ColorOsTargets.RECENT_TASK_CLASS) }
                .onFailure { error ->
                    OEnhanceLog.w("未找到最近任务数据类型", error)
                }
                .getOrNull()
                ?: return
        val setTitle = findTitleBindingMethod(headerClass, taskClass)
        val getTaskIcon = findTaskIconMethod(headerClass)
        val setTaskIcon = findTaskIconBindingMethod(headerClass)
        val getPackageName =
            HostReflection.findMethod(
                taskClass,
                ColorOsTargets.RECENT_TASK_GET_PACKAGE,
                parameterCount = 0,
            ) { method -> method.returnType == String::class.java }
        if (
            setTitle == null ||
                getTaskIcon == null ||
                setTaskIcon == null ||
                getPackageName == null
        ) {
            OEnhanceLog.w(
                "最近任务图标详情入口不完整：setTitle=${setTitle != null}, " +
                    "getTaskIcon=${getTaskIcon != null}, " +
                    "setTaskIcon=${setTaskIcon != null}, " +
                    "getPackageName=${getPackageName != null}",
            )
            return
        }
        val dockIconClass =
            runCatching {
                    hostLoader.loadClass(ColorOsTargets.LAUNCHER_DOCK_ICON_VIEW)
                }
                .getOrNull()
        val dockGetTask =
            dockIconClass?.let { type ->
                HostReflection.findMethod(
                    type,
                    ColorOsTargets.RECENT_TASK_GET_TASK,
                    parameterCount = 0,
                ) { method -> method.returnType == taskClass }
            }
        val dockSetIcon =
            dockIconClass?.let { type ->
                type.declaredMethods.firstOrNull { method ->
                    method.parameterCount == 1 &&
                        method.parameterTypes[0] == Drawable::class.java &&
                        method.returnType == Void.TYPE
                }?.also { method ->
                    method.isAccessible = true
                }
            }
        if (dockIconClass == null || dockGetTask == null || dockSetIcon == null) {
            OEnhanceLog.w(
                "最近任务 Dock 图标入口不完整：class=${dockIconClass != null}, " +
                    "getTask=${dockGetTask != null}, " +
                    "setIcon=${dockSetIcon != null}",
            )
        }

        hookMethod(setTitle).intercept { param ->
            val result = param.callOriginal()
            val header = param.instanceOrNull<View>() ?: return@intercept result
            val icon =
                runCatching {
                        HostReflection.invoke(header, getTaskIcon) as? View
                    }
                    .getOrNull()
                    ?: return@intercept result
            val taskView = header.parent as? View
            val task = param.args.getOrNull(0)
            if (task == null || taskView == null) {
                releaseIcon(icon)
                return@intercept result
            }
            bindTaskIcon(
                icon = icon,
                taskView = taskView,
                task = task,
                getPackageName = getPackageName,
            )
            result
        }
        hookMethod(setTaskIcon).intercept { param ->
            val result = param.callOriginal()
            val header = param.instanceOrNull<View>() ?: return@intercept result
            bindHeaderIcon(
                header = header,
                getTaskIcon = getTaskIcon,
                getPackageName = getPackageName,
                taskClass = taskClass,
            )
            result
        }
        if (dockIconClass != null && dockGetTask != null && dockSetIcon != null) {
            hookMethod(dockSetIcon).intercept { param ->
                val result = param.callOriginal()
                param.instanceOrNull<View>()?.let { icon ->
                    bindDockIcon(
                        icon = icon,
                        dockGetTask = dockGetTask,
                        getPackageName = getPackageName,
                    )
                }
                result
            }
        }
        bindExistingIcons(
            headerClass = headerClass,
            getTaskIcon = getTaskIcon,
            getPackageName = getPackageName,
            taskClass = taskClass,
            dockIconClass = dockIconClass,
            dockGetTask = dockGetTask,
        )
        OEnhanceLog.i("最近任务应用图标详情 Hook 安装完成")
    }

    override fun restoreNativeState() {
        val views = synchronized(iconListeners) { iconListeners.keys.toList() }
        views.forEach(::restoreIconBehavior)
        iconListeners.clear()
        val dockIcons = synchronized(dockIconListeners) { dockIconListeners.keys.toList() }
        dockIcons.forEach(::restoreDockIconBehavior)
        dockIconListeners.clear()
        viewListenerSnapshots.clear()
        OEnhanceLog.i("最近任务应用图标已恢复原生点击行为")
    }

    private fun restoreIconBehavior(icon: View) {
        if (applyListenerSnapshot(icon)) return
        runCatching {
                icon.setOnClickListener(null)
                icon.setOnLongClickListener(null)
                icon.isClickable = false
                icon.isLongClickable = false
            }
            .onFailure { error ->
                OEnhanceLog.w("恢复最近任务图标点击行为失败", error)
            }
    }

    private fun bindExistingIcons(
        headerClass: Class<*>,
        getTaskIcon: Method,
        getPackageName: Method,
        taskClass: Class<*>,
        dockIconClass: Class<*>?,
        dockGetTask: Method?,
    ) {
        Handler(Looper.getMainLooper()).post {
            runCatching {
                    currentActivities()
                        .mapNotNull { activity ->
                            runCatching { activity.window?.decorView }.getOrNull()
                        }
                        .forEach { root ->
                            visitViews(root) { view ->
                                if (headerClass.isInstance(view)) {
                                    bindHeaderIcon(
                                        header = view,
                                        getTaskIcon = getTaskIcon,
                                        getPackageName = getPackageName,
                                        taskClass = taskClass,
                                    )
                                }
                                if (
                                    dockIconClass != null &&
                                        dockIconClass.isInstance(view) &&
                                        dockGetTask != null
                                ) {
                                    bindDockIcon(
                                        icon = view,
                                        dockGetTask = dockGetTask,
                                        getPackageName = getPackageName,
                                    )
                                }
                            }
                        }
                }
                .onFailure { error ->
                    OEnhanceLog.w("扫描最近任务应用图标失败", error)
                }
        }
    }

    private fun bindDockIcon(
        icon: View,
        dockGetTask: Method,
        getPackageName: Method,
    ) {
        val task =
            runCatching {
                    HostReflection.invoke(icon, dockGetTask)
                }
                .getOrNull()
        val packageName =
            task?.let {
                runCatching {
                        HostReflection.invoke(it, getPackageName) as? String
                    }
                    .getOrNull()
            }?.takeIf(String::isNotBlank)
        if (packageName == null) {
            restoreDockIcon(icon)
            return
        }
        val existing = dockIconListeners[icon]?.get()
        if (existing != null) {
            existing.update(packageName)
            return
        }
        val listener = DockAppIconLongClickListener()
        listener.update(packageName)
        dockIconListeners[icon] = WeakReference(listener)
        captureListenerSnapshot(icon)
        icon.setOnLongClickListener(listener)
        icon.isLongClickable = true
        OEnhanceLog.i("已为最近任务 Dock 图标绑定应用详情长按：$packageName")
    }

    private fun restoreDockIcon(icon: View) {
        if (dockIconListeners.remove(icon) != null) {
            restoreDockIconBehavior(icon)
        }
    }

    private fun restoreDockIconBehavior(icon: View) {
        if (applyListenerSnapshot(icon)) return
        runCatching {
                icon.setOnLongClickListener(null)
                icon.isLongClickable = false
            }
            .onFailure { error ->
                OEnhanceLog.w("恢复最近任务 Dock 图标长按行为失败", error)
            }
    }

    private fun visitViews(
        view: View,
        visitor: (View) -> Unit,
    ) {
        visitor(view)
        if (view !is ViewGroup) return
        for (index in 0 until view.childCount) {
            visitViews(view.getChildAt(index), visitor)
        }
    }

    private fun bindHeaderIcon(
        header: View,
        getTaskIcon: Method,
        getPackageName: Method,
        taskClass: Class<*>,
    ) {
        val icon =
            runCatching {
                    HostReflection.invoke(header, getTaskIcon) as? View
                }
                .getOrNull()
                ?: return
        val taskView = header.parent as? View
        if (taskView == null) {
            releaseIcon(icon)
            return
        }
        val task =
            HostReflection
                .findMethod(
                    taskView.javaClass,
                    ColorOsTargets.RECENT_TASK_GET_TASK,
                    parameterCount = 0,
                ) { method -> method.returnType == taskClass }
                ?.let { method ->
                    runCatching {
                            HostReflection.invoke(taskView, method)
                        }
                        .getOrNull()
                }
                ?: run {
                    releaseIcon(icon)
                    return
                }
        bindTaskIcon(
            icon = icon,
            taskView = taskView,
            task = task,
            getPackageName = getPackageName,
        )
    }

    private fun currentActivities(): List<Activity> =
        runCatching {
                val threadClass = Class.forName("android.app.ActivityThread")
                val thread =
                    threadClass
                        .getMethod("currentActivityThread")
                        .invoke(null)
                val activitiesField =
                    threadClass.getDeclaredField("mActivities").apply {
                        isAccessible = true
                    }
                val activities =
                    activitiesField.get(thread) as? Map<*, *>
                        ?: return@runCatching emptyList()
                activities.values.mapNotNull { record ->
                    val activityField =
                        record?.javaClass?.getDeclaredField("activity")?.apply {
                            isAccessible = true
                        } ?: return@mapNotNull null
                    activityField.get(record) as? Activity
                }
            }
            .getOrDefault(emptyList())

    private fun bindTaskIcon(
        icon: View,
        taskView: View,
        task: Any,
        getPackageName: Method,
    ) {
        val packageName =
            runCatching {
                    HostReflection.invoke(task, getPackageName) as? String
                }
                .getOrNull()
                ?.takeIf(String::isNotBlank)
        if (packageName == null) {
            releaseIcon(icon)
            return
        }
        bindIcon(
            icon = icon,
            taskView = taskView,
            packageName = packageName,
        )
    }

    private fun bindIcon(
        icon: View,
        taskView: View,
        packageName: String,
    ) {
        val existing = iconListeners[icon]?.get()
        if (existing != null) {
            existing.update(taskView, packageName)
            return
        }
        val listener = RecentAppIconListener()
        listener.update(taskView, packageName)
        iconListeners[icon] = WeakReference(listener)
        captureListenerSnapshot(icon)
        icon.setOnClickListener(listener)
        icon.setOnLongClickListener(listener)
        icon.isClickable = true
        icon.isLongClickable = true
        OEnhanceLog.i(
            "已为最近任务图标绑定应用详情长按：$packageName, " +
                "taskView=${taskView.javaClass.simpleName}",
        )
    }

    private fun releaseIcon(icon: View) {
        if (iconListeners.remove(icon) != null) {
            restoreIconBehavior(icon)
        }
    }

    private fun findTitleBindingMethod(
        headerClass: Class<*>,
        taskClass: Class<*>,
    ): Method? {
        HostReflection.findMethod(
            headerClass,
            ColorOsTargets.LAUNCHER_TASK_HEADER_SET_TITLE,
            parameterCount = 1,
        ) { method ->
            method.parameterTypes[0] == taskClass && method.returnType == Void.TYPE
        }?.let { return it }
        return headerClass.declaredMethods.firstOrNull { method ->
            method.parameterCount == 1 &&
                method.parameterTypes[0] == taskClass &&
                method.returnType == Void.TYPE
        }?.also { method ->
            method.isAccessible = true
        }
    }

    private fun findTaskIconMethod(headerClass: Class<*>): Method? {
        HostReflection.findMethod(
            headerClass,
            ColorOsTargets.LAUNCHER_TASK_HEADER_GET_ICON,
            parameterCount = 0,
        ) { method ->
            method.returnType.name == ColorOsTargets.LAUNCHER_TASK_ICON_VIEW
        }?.let { return it }
        return headerClass.declaredMethods.firstOrNull { method ->
            method.parameterCount == 0 &&
                method.returnType.name == ColorOsTargets.LAUNCHER_TASK_ICON_VIEW
        }?.also { method ->
            method.isAccessible = true
        }
    }

    private fun findTaskIconBindingMethod(headerClass: Class<*>): Method? =
        headerClass.declaredMethods.firstOrNull { method ->
            method.parameterCount == 2 &&
                method.parameterTypes[0] == Drawable::class.java &&
                method.parameterTypes[1] == Int::class.javaObjectType &&
                method.returnType == Void.TYPE
        }?.also { method ->
            method.isAccessible = true
        }

    private inner class RecentAppIconListener :
        View.OnClickListener,
        View.OnLongClickListener {
        @Volatile private var taskView: View? = null
        @Volatile private var packageName: String? = null

        fun update(
            taskView: View,
            packageName: String,
        ) {
            this.taskView = taskView
            this.packageName = packageName
        }

        override fun onClick(view: View) {
            taskView?.performClick()
        }

        override fun onLongClick(view: View): Boolean {
            if (!session.isEffective(feature)) return false
            val currentPackage = packageName ?: return false
            val intent =
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", currentPackage, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            val started =
                runCatching { view.context.startActivity(intent) }
                    .onFailure { error ->
                        OEnhanceLog.w("打开应用详情失败：$currentPackage", error)
                    }
                    .isSuccess
            if (started) {
                OEnhanceLog.i("已从最近任务打开应用详情：$currentPackage")
            }
            return started
        }
    }

    private inner class DockAppIconLongClickListener : View.OnLongClickListener {
        @Volatile private var packageName: String? = null

        fun update(packageName: String) {
            this.packageName = packageName
        }

        override fun onLongClick(view: View): Boolean {
            if (!session.isEffective(feature)) return false
            val currentPackage = packageName ?: return false
            val intent =
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", currentPackage, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            val started =
                runCatching { view.context.startActivity(intent) }
                    .onFailure { error ->
                        OEnhanceLog.w(
                            "从最近任务 Dock 图标打开应用详情失败：$currentPackage",
                            error,
                        )
                    }
                    .isSuccess
            if (started) {
                OEnhanceLog.i(
                    "已从最近任务 Dock 图标打开应用详情：$currentPackage",
                )
            }
            return started
        }
    }
}
