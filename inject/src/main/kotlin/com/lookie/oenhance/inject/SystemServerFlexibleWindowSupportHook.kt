package com.lookie.oenhance.inject

import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import com.lookie.oenhance.contract.AppSelectionKey
import com.lookie.oenhance.contract.AppSelectionMode
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean

internal class SystemServerFlexibleWindowSupportHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW)
    private val feature = EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW
    private val applied = AtomicBoolean(false)
    private val failureLogged = AtomicBoolean(false)
    private var taskClass: Class<*>? = null
    private var taskBaseIntent: Method? = null
    private var taskRealActivity: Field? = null
    private var taskUserId: Field? = null
    private var activityRecordClass: Class<*>? = null
    private var activityRecordPackage: Field? = null
    private var activityRecordUserId: Field? = null

    override fun onHookHost() {
        val loader = hostLoader
        resolveObjectAccessors(loader)

        var found = 0
        var installed = 0
        for (className in TARGET_CLASSES) {
            val type =
                runCatching { loader.loadClass(className) }
                    .onFailure { OEnhanceLog.w("未找到浮窗准入类：$className", it) }
                    .getOrNull() ?: continue
            val methods = findSupportMethods(type)
            if (methods.isEmpty()) {
                OEnhanceLog.w(
                    "浮窗准入类缺少 ${ColorOsTargets.FLEXIBLE_WINDOW_SUPPORT_METHOD}(): " +
                        className,
                )
                continue
            }
            found += methods.size
            for (method in methods) {
                runCatching {
                        hookMethod(method).intercept { param ->
                            var targetPackage: String? = null
                            try {
                                if (session.isEffective(feature)) {
                                    targetPackage = allowedTargetPackage(method, param.args)
                                }
                            } catch (error: Throwable) {
                                if (failureLogged.compareAndSet(false, true)) {
                                    OEnhanceLog.w(
                                        "计算浮窗准入结果失败，保持宿主原生行为",
                                        error,
                                    )
                                }
                            }
                            if (targetPackage == null) {
                                param.callOriginal()
                            } else {
                                if (applied.compareAndSet(false, true)) {
                                    OEnhanceLog.i(
                                        "已解除应用浮窗限制：首个目标=$targetPackage, " +
                                            "entry=${method.declaringClass.simpleName}#" +
                                            "${method.name}/${method.parameterCount}",
                                    )
                                }
                                true
                            }
                        }
                    }
                    .onSuccess { installed += 1 }
                    .onFailure { error ->
                        OEnhanceLog.w(
                            "安装浮窗准入 Hook 失败：${method.toGenericString()}",
                            error,
                        )
                    }
            }
        }
        if (found == 0) {
            OEnhanceLog.w("未找到任何浮窗准入入口，功能保持原生行为")
        } else if (installed != found) {
            OEnhanceLog.w("浮窗准入 Hook 只安装 $installed/$found 个")
        } else {
            OEnhanceLog.i("浮窗准入 Hook 安装完成：$installed 个入口")
        }
    }

    private fun resolveObjectAccessors(loader: ClassLoader) {
        taskClass =
            runCatching { loader.loadClass(ColorOsTargets.WINDOW_TASK_CLASS) }
                .onFailure { OEnhanceLog.w("未找到 Task 类，浮窗目标包提取会缺少一路来源", it) }
                .getOrNull()
        taskClass?.let { type ->
            taskBaseIntent =
                HostReflection.findMethod(type, ColorOsTargets.WINDOW_TASK_BASE_INTENT_METHOD, 0)
            taskRealActivity =
                HostReflection.findField(type, ColorOsTargets.WINDOW_TASK_REAL_ACTIVITY_FIELD)
            taskUserId = findUserIdField(type)
        }
        activityRecordClass =
            runCatching { loader.loadClass(ColorOsTargets.WINDOW_ACTIVITY_RECORD_CLASS) }
                .onFailure {
                    OEnhanceLog.w(
                        "未找到 ActivityRecord 类，浮窗目标包提取会缺少一路来源",
                        it,
                    )
                }
                .getOrNull()
        activityRecordPackage =
            activityRecordClass?.let { type ->
                HostReflection.findField(
                    type,
                    ColorOsTargets.WINDOW_ACTIVITY_RECORD_PACKAGE_FIELD,
                )
            }
        activityRecordUserId = activityRecordClass?.let(::findUserIdField)
    }

    private fun findSupportMethods(type: Class<*>): List<Method> {
        val declared =
            runCatching { type.declaredMethods.toList() }
                .onFailure { OEnhanceLog.w("读取浮窗准入方法失败：${type.name}", it) }
                .getOrNull() ?: return emptyList()
        return declared
            .filter { method ->
                !method.isSynthetic &&
                    !method.isBridge &&
                    method.name == ColorOsTargets.FLEXIBLE_WINDOW_SUPPORT_METHOD &&
                    method.returnType == Boolean::class.javaPrimitiveType
            }
            .sortedBy { method -> method.toGenericString() }
    }

    private fun allowedTargetPackage(
        method: Method,
        args: Array<Any?>,
    ): String? {
        val probe = TargetPackageProbe()
        val methodUserId = readMethodUserId(method, args)
        for (slot in MethodParameterLayouts.get(method)) {
            val arg = args.getOrNull(slot.index) ?: continue
            val type = slot.type
            when {
                type == Intent::class.java -> {
                    val intent = arg as Intent
                    probe.addPackage(intent.component?.packageName, methodUserId)
                    probe.addPackage(
                        runCatching { intent.getPackage() }.getOrNull(),
                        methodUserId,
                    )
                }

                type == ActivityInfo::class.java -> {
                    val info = arg as ActivityInfo
                    probe.addPackage(
                        info.packageName,
                        activityInfoUserId(info) ?: methodUserId,
                    )
                }

                taskClass?.isAssignableFrom(type) == true -> {
                    val userId = readUserId(arg, taskUserId) ?: methodUserId
                    taskBaseIntent?.let { getter ->
                        val intent = runCatching { getter.invoke(arg) as? Intent }.getOrNull()
                        if (intent != null) {
                            probe.addPackage(intent.component?.packageName, userId)
                            probe.addPackage(
                                runCatching { intent.getPackage() }.getOrNull(),
                                userId,
                            )
                        }
                    }
                    taskRealActivity?.let { field ->
                        val component =
                            runCatching { field.get(arg) as? ComponentName }.getOrNull()
                        probe.addPackage(component?.packageName, userId)
                    }
                }

                activityRecordClass?.isAssignableFrom(type) == true -> {
                    val userId = readUserId(arg, activityRecordUserId) ?: methodUserId
                    activityRecordPackage?.let { field ->
                        probe.addPackage(
                            runCatching { field.get(arg) as? String }.getOrNull(),
                            userId,
                        )
                    }
                }

                type == String::class.java -> {
                    val raw = arg as String
                    if (slot.firstString || raw.contains('/')) {
                        probe.addPackage(packageFromTargetString(raw), methodUserId)
                    }
                }

                type == Bundle::class.java -> {
                    val bundle = arg as Bundle
                    val topActivity =
                        runCatching { bundle.getString("topActivityName") }.getOrNull()
                    probe.addPackage(packageFromTargetString(topActivity), methodUserId)
                }
            }
        }
        return probe.result()
    }

    private fun readMethodUserId(
        method: Method,
        args: Array<Any?>,
    ): Int? {
        for (slot in MethodParameterLayouts.get(method)) {
            if (slot.type != Int::class.javaPrimitiveType) continue
            val value = args.getOrNull(slot.index) as? Int ?: continue
            if (value >= 0) return value
        }
        for (slot in MethodParameterLayouts.get(method)) {
            val arg = args.getOrNull(slot.index) ?: continue
            when {
                slot.type == ActivityInfo::class.java ->
                    activityInfoUserId(arg as ActivityInfo)?.let { return it }
                taskClass?.isAssignableFrom(slot.type) == true ->
                    readUserId(arg, taskUserId)?.let { return it }
                activityRecordClass?.isAssignableFrom(slot.type) == true ->
                    readUserId(arg, activityRecordUserId)?.let { return it }
            }
        }
        return null
    }

    private fun TargetPackageProbe.addPackage(
        raw: String?,
        userId: Int?,
    ) {
        val packageName = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return
        if (isExcludedPackage(packageName)) excluded = true
        if (
            firstUsable == null &&
                isUsablePackage(packageName) &&
                isAllowedByScope(packageName, userId)
        ) {
            firstUsable = packageName
        }
    }

    private class TargetPackageProbe {
        var firstUsable: String? = null
        var excluded = false

        fun result(): String? = if (excluded) null else firstUsable
    }

    private fun packageFromTargetString(raw: String?): String? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return value.substringBefore('/').trim().takeIf { it.isNotEmpty() }
    }

    private fun isUsablePackage(packageName: String): Boolean =
        packageName == SYSTEM_PACKAGE || PACKAGE_NAME.matches(packageName)

    private fun isExcludedPackage(packageName: String): Boolean =
        packageName == ColorOsTargets.INTENT_RESOLVER_PACKAGE ||
            packageName == ColorOsTargets.GOOGLE_INTENT_RESOLVER_PACKAGE

    private fun isSelectedPackage(
        packageName: String,
        userId: Int?,
    ): Boolean =
        session.isAppSelected(
            AppSelectionKey.ALLOW_ALL_APPS_FLOATING_WINDOW,
            packageName,
            userId,
        )

    private fun isAllowedByScope(
        packageName: String,
        userId: Int?,
    ): Boolean =
        when (session.snapshot().allowAllAppsFloatingWindowSelectionMode) {
            AppSelectionMode.ALL_APPS -> true
            AppSelectionMode.SELECTED_APPS -> isSelectedPackage(packageName, userId)
        }

    private fun findUserIdField(type: Class<*>): Field? =
        HostReflection.findField(type, "mUserId")
            ?: HostReflection.findField(type, "userId")

    private fun readUserId(
        instance: Any?,
        field: Field?,
    ): Int? {
        if (instance == null || field == null) return null
        if (!field.declaringClass.isInstance(instance)) return null
        return runCatching { field.get(instance) as? Int }.getOrNull()
    }

    private fun activityInfoUserId(info: ActivityInfo): Int? {
        val uid = info.applicationInfo?.uid ?: return null
        if (uid < 0) return null
        return uid / PER_USER_RANGE
    }

    override fun restoreNativeState() {
        OEnhanceLog.i("悬浮小窗已恢复系统原生应用限制")
    }

    private companion object {
        const val SYSTEM_PACKAGE = "android"
        const val PER_USER_RANGE = 100000
        val PACKAGE_NAME = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+")
        val TARGET_CLASSES =
            listOf(
                ColorOsTargets.FLEXIBLE_WINDOW_UTILS,
                ColorOsTargets.FLEXIBLE_TASK_CONTROLLER,
                ColorOsTargets.FLEXIBLE_WINDOW_MANAGER_SERVICE,
            )
    }
}
