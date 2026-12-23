package com.lookie.oenhance.inject

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.View
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.ref.WeakReference
import java.lang.reflect.Method
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicBoolean

internal class LauncherRecentAppDetailsHook : OEnhanceHooker() {
    private val feature = EnhancementFeature.RECENT_APP_ICON_DETAILS
    private val firstBoundLogged = AtomicBoolean(false)
    private val iconListeners =
        Collections.synchronizedMap(
            WeakHashMap<View, WeakReference<RecentAppIconListener>>(),
        )

    override fun onHookHost() {
        firstBoundLogged.set(false)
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
        val getPackageName =
            HostReflection.findMethod(
                taskClass,
                ColorOsTargets.RECENT_TASK_GET_PACKAGE,
                parameterCount = 0,
            ) { method -> method.returnType == String::class.java }
        if (setTitle == null || getTaskIcon == null || getPackageName == null) {
            OEnhanceLog.w(
                "最近任务图标详情入口不完整：setTitle=${setTitle != null}, " +
                    "getTaskIcon=${getTaskIcon != null}, " +
                    "getPackageName=${getPackageName != null}",
            )
            return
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
            val packageName =
                runCatching {
                        HostReflection.invoke(task, getPackageName) as? String
                    }
                    .getOrNull()
                    ?.takeIf(String::isNotBlank)
            if (
                packageName == null ||
                    taskView.javaClass.name == ColorOsTargets.LAUNCHER_GROUPED_TASK_VIEW
            ) {
                releaseIcon(icon)
                return@intercept result
            }
            bindIcon(
                icon = icon,
                taskView = taskView,
                packageName = packageName,
            )
            result
        }
        OEnhanceLog.i("最近任务应用图标详情 Hook 安装完成")
    }

    override fun restoreNativeState() {
        val views = synchronized(iconListeners) { iconListeners.keys.toList() }
        views.forEach(::restoreIconBehavior)
        iconListeners.clear()
        OEnhanceLog.i("最近任务应用图标已恢复原生点击行为")
    }

    private fun restoreIconBehavior(icon: View) {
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
        icon.setOnClickListener(listener)
        icon.setOnLongClickListener(listener)
        icon.isClickable = true
        icon.isLongClickable = true
        if (firstBoundLogged.compareAndSet(false, true)) {
            OEnhanceLog.i("已为最近任务图标绑定应用详情长按：$packageName")
        }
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
            if (!reader.isEffective(feature)) return false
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
}
