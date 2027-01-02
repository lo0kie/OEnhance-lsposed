package com.lookie.oenhance.inject

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Binder
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.reflect.Method
import java.util.Comparator

private const val REPORT_PARAMETER_COUNT = 3

internal class AllowAllAppsCloneReflection(
    private val hostLoader: ClassLoader,
) {
    @Volatile private var cachedSystemContext: Context? = null
    @Volatile private var cachedDataManager: Any? = null
    @Volatile private var cachedConfigManager: Any? = null
    @Volatile private var isRelatedMethod: Method? = null

    fun dataManagerInstance(fallback: Any?): Any? {
        val direct =
            fallback?.takeIf { it.javaClass.name == ColorOsTargets.MULTI_APP_DATA_MANAGER }
        val resolved =
            direct
                ?: cachedDataManager
                ?: resolveSingleton(ColorOsTargets.MULTI_APP_DATA_MANAGER, "getInstance")
        if (resolved != null) cachedDataManager = resolved
        return resolved
    }

    fun configManagerInstance(): Any? {
        val resolved =
            cachedConfigManager
                ?: resolveSingleton(ColorOsTargets.MULTI_APP_CONFIG_MANAGER, "getInstance")
        if (resolved != null) cachedConfigManager = resolved
        return resolved
    }

    fun isRelatedOrNull(
        configManager: Any,
        packageName: String,
    ): Boolean? {
        val method =
            isRelatedMethod
                ?: HostReflection.findMethod(
                    configManager.javaClass,
                    ColorOsTargets.MULTI_APP_IS_RELATED,
                    1,
                ) { candidate ->
                    candidate.parameterTypes[0] == String::class.java &&
                        candidate.returnType == Boolean::class.javaPrimitiveType
                }?.also { isRelatedMethod = it }
        return method?.let { resolvedMethod ->
            runCatching {
                    HostReflection.invoke(configManager, resolvedMethod, packageName) as? Boolean
                }
                .getOrNull()
        }
    }

    fun systemContext(): Context? {
        val context =
            cachedSystemContext
                ?: runCatching {
                    val activityThreadClass = Class.forName("android.app.ActivityThread")
                    val thread =
                        activityThreadClass.getMethod("currentActivityThread").invoke(null)
                            ?: activityThreadClass.getMethod("systemMain").invoke(null)
                    thread?.javaClass?.getMethod("getSystemContext")?.invoke(thread) as? Context
                }
                    .getOrNull()
        if (context != null) cachedSystemContext = context
        return context
    }

    private fun resolveSingleton(
        className: String,
        methodName: String,
    ): Any? {
        val clazz = runCatching { hostLoader.loadClass(className) }.getOrNull()
        val method = clazz?.let { HostReflection.findMethod(it, methodName, 0) }
        return method?.let { runCatching { it.invoke(null) }.getOrNull() }
    }
}

internal class AllowAllAppsCloneListBuilder(
    private val reflection: AllowAllAppsCloneReflection,
    private val hostLoader: ClassLoader,
    private val logApplied: (String) -> Unit,
) {
    @Volatile private var createInfoMethod: Method? = null
    @Volatile private var dataManagerGetInfosMethod: Method? = null
    @Volatile private var comparator: Comparator<*>? = null
    @Volatile private var comparatorResolved = false

    fun augmentOtherApps(
        dataManager: Any,
        base: List<*>,
    ): List<*> {
        val packageManager = reflection.systemContext()?.packageManager
        val recommend = recommendList(dataManager)
        return if (packageManager != null && recommend != null) {
            buildAugmented(dataManager, base, packageManager, recommend)
        } else {
            base
        }
    }

    private fun buildAugmented(
        dataManager: Any,
        base: List<*>,
        packageManager: PackageManager,
        recommend: List<*>,
    ): List<*> {
        val existing = HashSet<String>()
        collectPackageNames(base, existing)
        collectPackageNames(recommend, existing)
        val configManager = reflection.configManagerInstance()
        val result = ArrayList<Any?>(base.size)
        result.addAll(base)
        var added = 0
        for ((packageName, applicationInfo) in launchableApplications(packageManager)) {
            if (configManager != null &&
                packageName !in existing &&
                reflection.isRelatedOrNull(configManager, packageName) == false
            ) {
                val info = createInfo(dataManager, packageName, applicationInfo, packageManager)
                if (info != null) {
                    result.add(info)
                    existing.add(packageName)
                    added += 1
                }
            }
        }
        if (added > 0) {
            sortInfos(result)
            logApplied("分身列表补充 $added 个应用")
        }
        return if (added > 0) result else base
    }

    private fun recommendList(dataManager: Any): List<*>? {
        val method =
            dataManagerGetInfosMethod
                ?: HostReflection.findMethod(
                    dataManager.javaClass,
                    ColorOsTargets.MULTI_APP_GET_INFOS,
                    1,
                ) { candidate ->
                    candidate.parameterTypes[0] == Int::class.javaPrimitiveType &&
                        List::class.java.isAssignableFrom(candidate.returnType)
                }?.also { dataManagerGetInfosMethod = it }
        return method?.let { resolvedMethod ->
            runCatching { HostReflection.invoke(dataManager, resolvedMethod, 1) as? List<*> }
                .getOrNull()
        }
    }

    private fun collectPackageNames(
        source: List<*>?,
        target: MutableSet<String>,
    ) {
        source?.forEach { info -> packageNameOf(info)?.let(target::add) }
    }

    private fun packageNameOf(info: Any?): String? =
        runCatching { info?.javaClass?.getMethod("getPackageName")?.invoke(info) as? String }
            .getOrNull()

    private fun titleOf(info: Any?): String? =
        runCatching { info?.javaClass?.getMethod("getTitle")?.invoke(info) as? String }
            .getOrNull()

    private fun launchableApplications(
        packageManager: PackageManager,
    ): Map<String, ApplicationInfo> {
        val identity = Binder.clearCallingIdentity()
        val result = LinkedHashMap<String, ApplicationInfo>()
        try {
            val intent =
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                }
            val resolved =
                runCatching { packageManager.queryIntentActivities(intent, 0) }
                    .getOrNull()
                    .orEmpty()
            for (info in resolved) {
                val activity = info.activityInfo
                val packageName = activity?.packageName
                val applicationInfo = activity?.applicationInfo
                if (packageName != null && applicationInfo != null && packageName !in result) {
                    result[packageName] = applicationInfo
                }
            }
        } finally {
            Binder.restoreCallingIdentity(identity)
        }
        return result
    }

    private fun createInfo(
        dataManager: Any,
        packageName: String,
        applicationInfo: ApplicationInfo,
        packageManager: PackageManager,
    ): Any? {
        val method =
            createInfoMethod
                ?: HostReflection.findMethod(dataManager.javaClass, "createMultiAppInfo", 1) {
                        candidate ->
                    candidate.parameterTypes[0] == String::class.java &&
                        candidate.returnType.name == ColorOsTargets.MULTI_APP_INFO_CLASS
                }?.also { createInfoMethod = it }
        val nativeInfo =
            method?.let { resolvedMethod ->
                runCatching { HostReflection.invoke(dataManager, resolvedMethod, packageName) }
                    .getOrNull()
            }
        return nativeInfo ?: createFallbackInfo(packageName, applicationInfo, packageManager)
    }

    private fun createFallbackInfo(
        packageName: String,
        applicationInfo: ApplicationInfo,
        packageManager: PackageManager,
    ): Any? {
        val infoClass =
            runCatching { hostLoader.loadClass(ColorOsTargets.MULTI_APP_INFO_CLASS) }.getOrNull()
        val info =
            infoClass?.let { runCatching { it.getDeclaredConstructor().newInstance() }.getOrNull() }
        if (info != null) {
            val label =
                runCatching { applicationInfo.loadLabel(packageManager).toString() }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: packageName
            val clazz = info.javaClass
            invokeSetter(clazz, info, "setPackageName", String::class.java, packageName)
            invokeSetter(clazz, info, "setTitle", String::class.java, label)
            invokeSetter(clazz, info, "setAccessMode", Int::class.java, 0)
            invokeSetter(clazz, info, "setStatus", Int::class.java, 2)
        }
        return info
    }

    private fun invokeSetter(
        clazz: Class<*>,
        info: Any,
        name: String,
        parameterType: Class<*>,
        value: Any?,
    ) {
        runCatching { clazz.getMethod(name, parameterType).invoke(info, value) }
            .onFailure { error ->
                OEnhanceLog.d { "设置 MultiAppInfo.$name 失败：${error.message}" }
            }
            .fold({}, {})
    }

    private fun sortInfos(list: MutableList<Any?>) {
        val currentComparator = multiAppComparator()
        val sorted =
            currentComparator != null &&
                runCatching {
                    @Suppress("UNCHECKED_CAST")
                    java.util.Collections.sort(
                        list as MutableList<Any>,
                        currentComparator as Comparator<Any>,
                    )
                    true
                }.getOrDefault(false)
        if (!sorted) {
            list.sortWith(
                Comparator { left, right ->
                    (titleOf(left) ?: "").compareTo(titleOf(right) ?: "", ignoreCase = true)
                },
            )
        }
    }

    private fun multiAppComparator(): Comparator<*>? {
        if (!comparatorResolved) {
            comparatorResolved = true
            comparator =
                runCatching {
                    val comparatorClass =
                        hostLoader.loadClass(ColorOsTargets.MULTI_APP_INFO_COMPARATOR_CLASS)
                    comparatorClass.getDeclaredConstructor().newInstance() as Comparator<*>
                }.getOrNull()
        }
        return comparator
    }
}

internal class AllowAllAppsCloneInstaller(
    private val reflection: AllowAllAppsCloneReflection,
) {
    private data class InstallTarget(
        val configManager: Any,
        val dependencies: Any,
        val addCreated: Method,
        val updateInfo: Method,
        val syncOps: Method,
        val startUser: Method,
        val report: Method,
    )

    fun handleInstallExisting(
        service: Any,
        packageName: String,
        userId: Int,
    ): Boolean {
        val target = resolveInstallTarget(service, packageName, userId)
        if (target != null) executeInstall(service, target, packageName, userId)
        return target != null
    }

    private fun resolveInstallTarget(
        service: Any,
        packageName: String,
        userId: Int,
    ): InstallTarget? {
        val hasFeature =
            HostReflection.readField(service, ColorOsTargets.MULTI_APP_HAS_FEATURE_FIELD) as? Boolean
        val isCloneMethod =
            HostReflection.findMethod(
                service.javaClass,
                ColorOsTargets.MULTI_APP_IS_CLONE_USER_ID,
                1,
            ) { candidate ->
                candidate.parameterTypes[0] == Int::class.javaPrimitiveType &&
                    candidate.returnType == Boolean::class.javaPrimitiveType
            }
        val isClone =
            isCloneMethod?.let { runCatching { HostReflection.invoke(service, it, userId) as? Boolean }.getOrNull() }
        val configManager =
            HostReflection.readField(service, ColorOsTargets.MULTI_APP_CONFIG_MANAGER_FIELD)
        val dependencies =
            HostReflection.readField(service, ColorOsTargets.MULTI_APP_DEPENDENCIES_FIELD)
        val related =
            configManager?.let { reflection.isRelatedOrNull(it, packageName) }
        val addCreated = configManager?.let(::findAddCreated)
        val updateInfo = dependencies?.let(::findUpdateInfo)
        val syncOps = findSyncOps(service)
        val startUser = findStartUser(service)
        val report = findReport(service)
        val valid =
            hasFeature == true &&
                isClone == true &&
                related == false &&
                dependencies != null &&
                addCreated != null &&
                updateInfo != null &&
                syncOps != null &&
                startUser != null &&
                report != null
        return if (valid) {
            InstallTarget(
                configManager = configManager,
                dependencies = dependencies,
                addCreated = addCreated,
                updateInfo = updateInfo,
                syncOps = syncOps,
                startUser = startUser,
                report = report,
            )
        } else {
            null
        }
    }

    private fun findAddCreated(configManager: Any): Method? =
        HostReflection.findMethod(
            configManager.javaClass,
            ColorOsTargets.MULTI_APP_ADD_CREATED,
            2,
        ) { candidate ->
            candidate.parameterTypes[0] == String::class.java &&
                candidate.parameterTypes[1] == Int::class.javaPrimitiveType
        }

    private fun findUpdateInfo(dependencies: Any): Method? =
        HostReflection.findMethod(
            dependencies.javaClass,
            ColorOsTargets.MULTI_APP_UPDATE_MULTI_INFO_TO_LIST,
            1,
        ) { candidate -> candidate.parameterTypes[0] == String::class.java }

    private fun findSyncOps(service: Any): Method? =
        HostReflection.findMethod(
            service.javaClass,
            ColorOsTargets.MULTI_APP_SYNC_OPS,
            2,
        ) { candidate ->
            candidate.parameterTypes[0] == String::class.java &&
                candidate.parameterTypes[1] == Int::class.javaPrimitiveType
        }

    private fun findStartUser(service: Any): Method? =
        HostReflection.findMethod(
            service.javaClass,
            ColorOsTargets.MULTI_APP_START_USER,
            2,
        ) { candidate ->
            candidate.parameterTypes[0] == Boolean::class.javaPrimitiveType &&
                candidate.parameterTypes[1] == Int::class.javaPrimitiveType &&
                candidate.returnType == Boolean::class.javaPrimitiveType
        }

    private fun findReport(service: Any): Method? =
        HostReflection.findMethod(
            service.javaClass,
            ColorOsTargets.MULTI_APP_REPORT_INSTALL_START_RESULT,
            REPORT_PARAMETER_COUNT,
        ) { candidate ->
            candidate.parameterTypes[0] == String::class.java &&
                candidate.parameterTypes[1] == Int::class.javaPrimitiveType &&
                candidate.parameterTypes[2] == Boolean::class.javaPrimitiveType
        }

    private fun executeInstall(
        service: Any,
        target: InstallTarget,
        packageName: String,
        userId: Int,
    ) {
        HostReflection.invoke(target.configManager, target.addCreated, packageName, userId)
        HostReflection.invoke(target.dependencies, target.updateInfo, packageName)
        HostReflection.invoke(service, target.syncOps, packageName, userId)
        val identity = Binder.clearCallingIdentity()
        try {
            val started =
                HostReflection.invoke(service, target.startUser, true, userId) as? Boolean ?: false
            HostReflection.invoke(service, target.report, packageName, userId, started)
        } finally {
            Binder.restoreCallingIdentity(identity)
        }
    }
}
