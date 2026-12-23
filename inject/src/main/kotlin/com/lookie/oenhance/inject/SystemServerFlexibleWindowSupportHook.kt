package com.lookie.oenhance.inject

import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean

internal class SystemServerFlexibleWindowSupportHook : OEnhanceHooker() {
    private val feature = EnhancementFeature.ALLOW_ALL_APPS_FLOATING_WINDOW
    private val applied = AtomicBoolean(false)
    private val failureLogged = AtomicBoolean(false)
    private var taskClass: Class<*>? = null
    private var taskBaseIntent: Method? = null
    private var taskRealActivity: Field? = null
    private var activityRecordClass: Class<*>? = null
    private var activityRecordPackage: Field? = null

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
                                if (reader.isEffective(feature)) {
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
        val packages = targetPackages(method, args)
        if (packages.isEmpty()) return null
        if (packages.any(::isExcludedPackage)) return null
        return packages.firstOrNull(::isUsablePackage)
    }

    private fun targetPackages(
        method: Method,
        args: Array<Any?>,
    ): List<String> {
        val result = ArrayList<String>(3)
        val parameterTypes = method.parameterTypes
        val firstStringIndex = parameterTypes.indexOfFirst { type -> type == String::class.java }
        parameterTypes.forEachIndexed { index, type ->
            val arg = args.getOrNull(index) ?: return@forEachIndexed
            when {
                type == Intent::class.java -> {
                    val intent = arg as Intent
                    result.addPackage(intent.component?.packageName)
                    result.addPackage(runCatching { intent.getPackage() }.getOrNull())
                }

                type == ActivityInfo::class.java -> {
                    result.addPackage((arg as ActivityInfo).packageName)
                }

                taskClass?.isAssignableFrom(type) == true -> {
                    taskBaseIntent?.let { getter ->
                        val intent = runCatching { getter.invoke(arg) as? Intent }.getOrNull()
                        if (intent != null) {
                            result.addPackage(intent.component?.packageName)
                            result.addPackage(runCatching { intent.getPackage() }.getOrNull())
                        }
                    }
                    taskRealActivity?.let { field ->
                        val component =
                            runCatching { field.get(arg) as? ComponentName }.getOrNull()
                        result.addPackage(component?.packageName)
                    }
                }

                activityRecordClass?.isAssignableFrom(type) == true -> {
                    activityRecordPackage?.let { field ->
                        result.addPackage(
                            runCatching { field.get(arg) as? String }.getOrNull(),
                        )
                    }
                }

                type == String::class.java -> {
                    val raw = arg as String
                    if (index == firstStringIndex || raw.contains('/')) {
                        result.addPackage(packageFromTargetString(raw))
                    }
                }

                type == Bundle::class.java -> {
                    val bundle = arg as Bundle
                    val topActivity =
                        runCatching { bundle.getString("topActivityName") }.getOrNull()
                    result.addPackage(packageFromTargetString(topActivity))
                }
            }
        }
        return result
    }

    private fun MutableList<String>.addPackage(raw: String?) {
        val packageName = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return
        if (packageName !in this) add(packageName)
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

    override fun restoreNativeState() {
        OEnhanceLog.i("悬浮小窗已恢复系统原生应用限制")
    }

    private companion object {
        const val SYSTEM_PACKAGE = "android"
        val PACKAGE_NAME = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+")
        val TARGET_CLASSES =
            listOf(
                ColorOsTargets.FLEXIBLE_WINDOW_UTILS,
                ColorOsTargets.FLEXIBLE_TASK_CONTROLLER,
                ColorOsTargets.FLEXIBLE_WINDOW_MANAGER_SERVICE,
            )
    }
}
