package com.lookie.oenhance.inject

import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import com.highcapable.yukihookapi.hook.param.HookParam
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.concurrent.atomic.AtomicBoolean

internal class SystemServerSplitScreenSupportHook : OEnhanceHooker() {
    private val feature = EnhancementFeature.ALLOW_ALL_APPS_SPLIT_SCREEN
    private val applied = AtomicBoolean(false)
    private val failureLogged = AtomicBoolean(false)
    private var taskClass: Class<*>? = null
    private var taskBaseIntent: Method? = null
    private var taskRealActivity: Field? = null
    private var taskTopVisibleActivity: Method? = null
    private var activityRecordClass: Class<*>? = null
    private var activityRecordPackage: Field? = null
    private var taskFragmentAtmService: Field? = null
    private var activityRecordAtmService: Field? = null
    private var serviceAtms: Field? = null
    private var atmSupportsMultiWindow: Field? = null
    private var atmSupportsSplitScreen: Field? = null
    private var flexibleWindowServiceClass: Class<*>? = null
    private var flexibleWindowServiceGetInstance: Method? = null
    private var flexibleWindowServiceIsSplitEnabled: Method? = null

    override fun onHookHost() {
        val loader = hostLoader
        resolveAccessors(loader)

        var found = 0
        var installed = 0

        val taskClass = taskClass
        val taskFragmentClass =
            loadHostClass(loader, ColorOsTargets.WINDOW_TASK_FRAGMENT_CLASS, "TaskFragment")
        val activityRecordClass = activityRecordClass
        val serviceClass =
            loadHostClass(
                loader,
                ColorOsTargets.SPLIT_SCREEN_MANAGER_SERVICE_CLASS,
                "分屏管理服务",
            )
        val readerClass =
            loadHostClass(
                loader,
                ColorOsTargets.SPLIT_SCREEN_APP_READER_CLASS,
                "分屏应用策略",
            )

        val allowHooks =
            listOfNotNull(
                taskFragmentClass?.let { type ->
                    Triple(
                        type,
                        HostReflection.findMethod(
                            type,
                            ColorOsTargets.SUPPORTS_MULTI_WINDOW_IN_DISPLAY_AREA,
                            parameterCount = 1,
                        ) { method ->
                            method.returnType == Boolean::class.javaPrimitiveType
                        },
                        "TaskFragment.supportsMultiWindowInDisplayArea",
                    ) to false
                },
                activityRecordClass?.let { type ->
                    Triple(
                        type,
                        HostReflection.findMethod(
                            type,
                            ColorOsTargets.SUPPORTS_MULTI_WINDOW_IN_DISPLAY_AREA,
                            parameterCount = 1,
                        ) { method ->
                            method.returnType == Boolean::class.javaPrimitiveType
                        },
                        "ActivityRecord.supportsMultiWindowInDisplayArea",
                    ) to false
                },
                taskClass?.let { type ->
                    Triple(
                        type,
                        HostReflection.findMethod(
                            type,
                            ColorOsTargets.SUPPORTS_SPLIT_SCREEN_WINDOWING_MODE,
                            parameterCount = 1,
                        ) { method ->
                            method.returnType == Boolean::class.javaPrimitiveType
                        },
                        "Task.supportsSplitScreenWindowingModeInDisplayArea",
                    ) to true
                },
                activityRecordClass?.let { type ->
                    Triple(
                        type,
                        HostReflection.findMethod(
                            type,
                            ColorOsTargets.SUPPORTS_SPLIT_SCREEN_WINDOWING_MODE,
                            parameterCount = 1,
                        ) { method ->
                            method.returnType == Boolean::class.javaPrimitiveType
                        },
                        "ActivityRecord.supportsSplitScreenWindowingModeInDisplayArea",
                    ) to true
                },
                serviceClass?.let { type ->
                    Triple(
                        type,
                        HostReflection.findMethod(
                            type,
                            ColorOsTargets.SUPPORTS_MULTI_WINDOW_IN_DISPLAY_AREA,
                            parameterCount = 1,
                        ) { method ->
                            method.parameterTypes[0] == ActivityInfo::class.java &&
                                method.returnType == Boolean::class.javaPrimitiveType
                        },
                        "OplusSplitScreenManagerService.supportsMultiWindowInDisplayArea",
                    ) to false
                },
            ).filter { it.first.second != null }

        for ((hook, requiresSplitSupport) in allowHooks) {
            val (_, method, label) = hook
            if (method == null) continue
            found += 1
            if (
                installAllowHook(
                    method = method,
                    label = label,
                    requiresSplitSupport = requiresSplitSupport,
                )
            ) {
                installed += 1
            }
        }

        val blacklistHooks =
            readerClass?.let { type ->
                listOf(
                    HostReflection.findMethod(
                        type,
                        ColorOsTargets.SPLIT_SCREEN_IS_IN_POCKET_STUDIO_BLACK_LIST,
                        parameterCount = 2,
                    ) { method ->
                        method.parameterTypes[0] == String::class.java &&
                            method.parameterTypes[1] == String::class.java &&
                            method.returnType == Boolean::class.javaPrimitiveType
                    } to "isInPocketStudioBlackList",
                    HostReflection.findMethod(
                        type,
                        ColorOsTargets.SPLIT_SCREEN_IS_IN_POCKET_STUDIO_MULTI_WINDOW_BLACK_LIST,
                        parameterCount = 2,
                    ) { method ->
                        method.parameterTypes[0] == String::class.java &&
                            method.parameterTypes[1] == String::class.java &&
                            method.returnType == Boolean::class.javaPrimitiveType
                    } to "isInPocketStudioMultiWindowModeBlackList",
                    HostReflection.findMethod(
                        type,
                        ColorOsTargets.SPLIT_SCREEN_IS_IN_PS_FORCE_TO_UNRESIZABLE_LIST,
                        parameterCount = 1,
                    ) { method ->
                        method.parameterTypes[0] == String::class.java &&
                            method.returnType == Boolean::class.javaPrimitiveType
                    } to "isInPsForceToUnResizableList",
                )
            }.orEmpty()

        for ((method, label) in blacklistHooks) {
            if (method == null) continue
            found += 1
            if (installReaderBlacklistHook(method, label)) {
                installed += 1
            }
        }

        val forbidActivityHook =
            readerClass?.let { type ->
                HostReflection.findMethod(
                    type,
                    ColorOsTargets.SPLIT_SCREEN_IS_IN_FORBID_ACTIVITY_LIST,
                    parameterCount = 1,
                ) { method ->
                    method.parameterTypes[0] == String::class.java &&
                        method.returnType == Boolean::class.javaPrimitiveType
                }
            }
        if (forbidActivityHook != null) {
            found += 1
            if (installForbidActivityHook(forbidActivityHook)) {
                installed += 1
            }
        }

        if (found == 0) {
            OEnhanceLog.w("未找到任何分屏准入入口，功能保持原生行为")
        } else if (installed != found) {
            OEnhanceLog.w("分屏准入 Hook 只安装 $installed/$found 个")
        } else {
            OEnhanceLog.i("分屏准入 Hook 安装完成：$installed 个入口")
        }
    }

    private fun installAllowHook(
        method: Method,
        label: String,
        requiresSplitSupport: Boolean,
    ): Boolean =
        runCatching {
                hookMethod(method).intercept { param ->
                    var targetPackage: String? = null
                    try {
                        val instance = param.instanceOrNull<Any>()
                        if (
                            isFeatureEnabled() &&
                                param.args.getOrNull(0) != null &&
                                platformSupports(instance, requiresSplitSupport)
                        ) {
                            targetPackage =
                                allowedTargetPackage(
                                    instance = instance,
                                    method = method,
                                    args = param.args,
                                )
                        }
                    } catch (error: Throwable) {
                        logFailure(label, error)
                    }
                    if (targetPackage == null) {
                        param.callOriginal()
                    } else {
                        logApplied(targetPackage, label)
                        true
                    }
                }
                true
            }
            .onFailure { error ->
                OEnhanceLog.w("安装分屏准入 Hook 失败：$label", error)
            }
            .getOrDefault(false)

    private fun installReaderBlacklistHook(
        method: Method,
        label: String,
    ): Boolean =
        runCatching {
                hookMethod(method).intercept { param ->
                    val original = param.callOriginal()
                    if (original != true) return@intercept original
                    var targetPackage: String? = null
                    try {
                        if (isFeatureEnabled() && systemSplitEnabled() == true) {
                            targetPackage = allowedReaderPackage(param.args)
                        }
                    } catch (error: Throwable) {
                        logFailure(label, error)
                    }
                    if (targetPackage == null) {
                        true
                    } else {
                        logApplied(targetPackage, label)
                        false
                    }
                }
                true
            }
            .onFailure { error ->
                OEnhanceLog.w("安装分屏黑名单 Hook 失败：$label", error)
            }
            .getOrDefault(false)

    private fun installForbidActivityHook(method: Method): Boolean =
        runCatching {
                hookMethod(method).intercept { param ->
                    val original = param.callOriginal()
                    if (original != true) return@intercept original
                    val activityName = param.args.getOrNull(0) as? String
                    try {
                        if (
                            isFeatureEnabled() &&
                                !activityName.isNullOrBlank() &&
                                !isExcludedActivityName(activityName)
                        ) {
                            logApplied(activityName, "isInForbidActivityList")
                            false
                        } else {
                            true
                        }
                    } catch (error: Throwable) {
                        logFailure("isInForbidActivityList", error)
                        true
                    }
                }
                true
            }
            .onFailure { error ->
                OEnhanceLog.w("安装分屏禁用 Activity Hook 失败", error)
            }
            .getOrDefault(false)

    private fun resolveAccessors(loader: ClassLoader) {
        taskClass =
            runCatching { loader.loadClass(ColorOsTargets.WINDOW_TASK_CLASS) }
                .onFailure {
                    OEnhanceLog.w("未找到 Task 类，分屏目标包提取会缺少来源", it)
                }
                .getOrNull()
        taskClass?.let { type ->
            taskBaseIntent =
                HostReflection.findMethod(type, ColorOsTargets.WINDOW_TASK_BASE_INTENT_METHOD, 0)
            taskRealActivity =
                HostReflection.findField(type, ColorOsTargets.WINDOW_TASK_REAL_ACTIVITY_FIELD)
            taskTopVisibleActivity =
                HostReflection.findMethod(type, ColorOsTargets.WINDOW_TASK_TOP_VISIBLE_ACTIVITY, 0)
        }
        activityRecordClass =
            runCatching { loader.loadClass(ColorOsTargets.WINDOW_ACTIVITY_RECORD_CLASS) }
                .onFailure {
                    OEnhanceLog.w("未找到 ActivityRecord 类，分屏目标包提取会缺少来源", it)
                }
                .getOrNull()
        activityRecordPackage =
            activityRecordClass?.let { type ->
                HostReflection.findField(
                    type,
                    ColorOsTargets.WINDOW_ACTIVITY_RECORD_PACKAGE_FIELD,
                )
            }
        taskFragmentAtmService =
            runCatching { loader.loadClass(ColorOsTargets.WINDOW_TASK_FRAGMENT_CLASS) }
                .getOrNull()
                ?.let { type -> HostReflection.findField(type, ColorOsTargets.ATM_SERVICE_FIELD) }
        activityRecordAtmService =
            activityRecordClass?.let { type ->
                HostReflection.findField(type, ColorOsTargets.ATM_SERVICE_FIELD)
            }
        val atmServiceClass =
            runCatching {
                    loader.loadClass(ColorOsTargets.ACTIVITY_TASK_MANAGER_SERVICE_CLASS)
                }
                .onFailure {
                    OEnhanceLog.w("未找到 ActivityTaskManagerService 类", it)
                }
                .getOrNull()
        atmServiceClass?.let { type ->
            atmSupportsMultiWindow =
                HostReflection.findField(type, ColorOsTargets.ATM_SUPPORTS_MULTI_WINDOW_FIELD)
            atmSupportsSplitScreen =
                HostReflection.findField(type, ColorOsTargets.ATM_SUPPORTS_SPLIT_SCREEN_FIELD)
        }
        serviceAtms =
            runCatching {
                    loader.loadClass(ColorOsTargets.SPLIT_SCREEN_MANAGER_SERVICE_CLASS)
                }
                .getOrNull()
                ?.let { type -> HostReflection.findField(type, ColorOsTargets.SPLIT_SCREEN_ATMS_FIELD) }
        flexibleWindowServiceClass =
            runCatching {
                    loader.loadClass(ColorOsTargets.FLEXIBLE_WINDOW_MANAGER_SERVICE)
                }
                .getOrNull()
        flexibleWindowServiceClass?.let { type ->
            flexibleWindowServiceGetInstance =
                HostReflection.findMethod(
                    type,
                    ColorOsTargets.FLEXIBLE_WINDOW_GET_INSTANCE_METHOD,
                    parameterCount = 1,
                ) { method -> Modifier.isStatic(method.modifiers) }
            flexibleWindowServiceIsSplitEnabled =
                HostReflection.findMethod(
                    type,
                    ColorOsTargets.FLEXIBLE_WINDOW_IS_SPLIT_SCREEN_ENABLED_METHOD,
                    parameterCount = 0,
                ) { method -> method.returnType == Boolean::class.javaPrimitiveType }
        }
    }

    private fun platformSupports(
        instance: Any?,
        requiresSplitSupport: Boolean,
    ): Boolean {
        val atmService = findAtmService(instance) ?: return false
        if (readBooleanField(atmSupportsMultiWindow, atmService) != true) return false
        if (requiresSplitSupport) {
            if (readBooleanField(atmSupportsSplitScreen, atmService) != true) return false
        }
        return true
    }

    private fun findAtmService(instance: Any?): Any? {
        if (instance == null) return null
        return readObjectField(taskFragmentAtmService, instance)
            ?: readObjectField(activityRecordAtmService, instance)
            ?: readObjectField(serviceAtms, instance)
    }

    private fun readObjectField(field: Field?, instance: Any?): Any? {
        if (field == null || instance == null) return null
        if (!field.declaringClass.isInstance(instance)) return null
        return runCatching { field.get(instance) }.getOrNull()
    }

    private fun readBooleanField(field: Field?, instance: Any?): Boolean? {
        if (field == null || instance == null) return null
        if (!field.declaringClass.isInstance(instance)) return null
        return runCatching { field.getBoolean(instance) }.getOrNull()
    }

    private fun allowedTargetPackage(
        instance: Any?,
        method: Method,
        args: Array<Any?>,
    ): String? {
        val packages = targetPackages(instance, method, args)
        if (packages.isEmpty()) return null
        if (packages.any(::isExcludedPackage)) return null
        return packages.firstOrNull(::isAllowedTargetPackage)
    }

    private fun targetPackages(
        instance: Any?,
        method: Method,
        args: Array<Any?>,
    ): List<String> {
        val result = ArrayList<String>(3)
        if (instance != null) {
            when {
                taskClass?.isInstance(instance) == true -> result.addAll(taskPackages(instance))
                activityRecordClass?.isInstance(instance) == true -> {
                    result.addPackage(readPackage(instance))
                }
            }
        }
        val parameterTypes = method.parameterTypes
        val firstStringIndex = parameterTypes.indexOfFirst { type -> type == String::class.java }
        parameterTypes.forEachIndexed { index, type ->
            val arg = args.getOrNull(index) ?: return@forEachIndexed
            when {
                type == Intent::class.java -> {
                    addIntentPackages(arg as Intent, result)
                }

                type == ActivityInfo::class.java -> {
                    result.addPackage((arg as ActivityInfo).packageName)
                }

                taskClass?.isAssignableFrom(type) == true -> {
                    result.addAll(taskPackages(arg))
                }

                activityRecordClass?.isAssignableFrom(type) == true -> {
                    result.addPackage(readPackage(arg))
                }

                type == String::class.java -> {
                    val raw = arg as String
                    if (index == firstStringIndex || raw.contains('/')) {
                        result.addPackage(packageFromTargetString(raw))
                    }
                }
            }
        }
        return result
    }

    private fun taskPackages(task: Any): List<String> {
        val result = ArrayList<String>(3)
        taskBaseIntent?.let { getter ->
            val intent = runCatching { getter.invoke(task) as? Intent }.getOrNull()
            if (intent != null) {
                addIntentPackages(intent, result)
            }
        }
        taskRealActivity?.let { field ->
            val component = readObjectField(field, task) as? ComponentName
            result.addPackage(component?.packageName)
        }
        taskTopVisibleActivity?.let { getter ->
            val record = runCatching { getter.invoke(task) }.getOrNull()
            result.addPackage(readPackage(record))
        }
        return result
    }

    private fun addIntentPackages(
        intent: Intent,
        result: MutableList<String>,
    ) {
        result.addPackage(intent.component?.packageName)
        result.addPackage(runCatching { intent.getPackage() }.getOrNull())
    }

    private fun readPackage(record: Any?): String? {
        val field = activityRecordPackage ?: return null
        return readObjectField(field, record) as? String
    }

    private fun allowedReaderPackage(args: Array<Any?>): String? {
        val first = args.getOrNull(0) as? String
        val second = args.getOrNull(1) as? String
        val firstPackage = first?.let(::packageFromTargetString)
        if (firstPackage != null && isAllowedTargetPackage(firstPackage)) return firstPackage
        val secondPackage = second?.let(::packageFromTargetString)
        if (secondPackage != null && isAllowedTargetPackage(secondPackage)) return secondPackage
        return null
    }

    private fun MutableList<String>.addPackage(raw: String?) {
        val packageName = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return
        if (packageName !in this) add(packageName)
    }

    private fun packageFromTargetString(raw: String?): String? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return value.substringBefore('/').trim().takeIf { it.isNotEmpty() }
    }

    private fun isAllowedTargetPackage(packageName: String): Boolean =
        isUsablePackage(packageName) && !isExcludedPackage(packageName)

    private fun isUsablePackage(packageName: String): Boolean =
        packageName == SYSTEM_PACKAGE || PACKAGE_NAME.matches(packageName)

    private fun isExcludedPackage(packageName: String): Boolean =
        packageName in EXCLUDED_PACKAGES

    private fun isExcludedActivityName(activityName: String): Boolean =
        EXCLUDED_PACKAGES.any { packageName ->
            activityName == packageName || activityName.startsWith("$packageName.")
        }

    private fun isFeatureEnabled(): Boolean = reader.isEffective(feature)

    private fun systemSplitEnabled(): Boolean? {
        val getInstance = flexibleWindowServiceGetInstance ?: return null
        val isSplitEnabled = flexibleWindowServiceIsSplitEnabled ?: return null
        return runCatching {
            val service = getInstance.invoke(null, null) ?: return null
            isSplitEnabled.invoke(service) as? Boolean
        }.getOrNull()
    }

    private fun logApplied(
        targetPackage: String,
        label: String,
    ) {
        if (applied.compareAndSet(false, true)) {
            OEnhanceLog.i("已解除应用分屏限制：首个目标=$targetPackage, entry=$label")
        }
    }

    private fun logFailure(
        label: String,
        error: Throwable,
    ) {
        if (failureLogged.compareAndSet(false, true)) {
            OEnhanceLog.w("计算分屏准入结果失败，保持宿主原生行为：$label", error)
        }
    }

    private fun loadHostClass(
        loader: ClassLoader,
        className: String,
        label: String,
    ): Class<*>? =
        runCatching { loader.loadClass(className) }
            .onFailure { OEnhanceLog.w("未找到${label}类：$className", it) }
            .getOrNull()

    override fun restoreNativeState() {
        OEnhanceLog.i("分屏支持范围已恢复系统原生限制")
    }

    private companion object {
        const val SYSTEM_PACKAGE = "android"
        val PACKAGE_NAME = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+")
        val EXCLUDED_PACKAGES =
            setOf(
                SYSTEM_PACKAGE,
                "com.android.systemui",
                "com.android.launcher",
                "com.android.intentresolver",
                "com.google.android.intentresolver",
            )
    }
}
