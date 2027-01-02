package com.lookie.oenhance.inject

import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.OEnhanceLog
import java.util.concurrent.atomic.AtomicBoolean

private const val LEGACY_IS_ALLOWED_PARAMETER_COUNT = 3

internal class SystemServerAllowAllAppsCloneHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec =
        FeatureSpec(EnhancementFeature.ALLOW_ALL_APPS_CLONE)
    private val feature = EnhancementFeature.ALLOW_ALL_APPS_CLONE
    private val appliedLogged = AtomicBoolean(false)
    private val reflection by lazy { AllowAllAppsCloneReflection(hostLoader) }
    private val listBuilder by lazy {
        AllowAllAppsCloneListBuilder(reflection, hostLoader, ::logApplied)
    }
    private val installer by lazy { AllowAllAppsCloneInstaller(reflection) }

    override fun onHookHost() {
        val dataManagerClass = loadHostClass(ColorOsTargets.MULTI_APP_DATA_MANAGER)
        val userServiceClass = loadHostClass(ColorOsTargets.MULTI_APP_USER_SERVICE_ENHANCE)
        val configManagerClass = loadHostClass(ColorOsTargets.MULTI_APP_CONFIG_MANAGER)
        val managerServiceClass = loadHostClass(ColorOsTargets.MULTI_APP_MANAGER_SERVICE)
        var installed = 0
        if (dataManagerClass != null &&
            installGetInfosHook(dataManagerClass, "OplusMultiAppDataManager")
        ) {
            installed += 1
        }
        if (userServiceClass != null &&
            installGetInfosHook(userServiceClass, "OplusUserManagerServiceEnhance")
        ) {
            installed += 1
        }
        if (configManagerClass != null) {
            if (installIsAllowedHook(configManagerClass)) {
                installed += 1
            }
            if (installLegacyIsAllowedHook(configManagerClass)) {
                installed += 1
            }
        }
        if (managerServiceClass != null && installInstallExistingHook(managerServiceClass)) {
            installed += 1
        }
        if (installed == 0) {
            OEnhanceLog.w("未找到应用分身准入入口，允许所有应用分身保持原生行为")
        } else {
            OEnhanceLog.i("允许所有应用分身 Hook 安装完成：$installed 个入口")
        }
    }

    private fun loadHostClass(name: String): Class<*>? =
        runCatching { hostLoader.loadClass(name) }
            .onFailure { error -> OEnhanceLog.w("未找到宿主类 $name", error) }
            .getOrNull()

    private fun installGetInfosHook(
        hostClass: Class<*>,
        label: String,
    ): Boolean {
        val method =
            HostReflection.findMethod(hostClass, ColorOsTargets.MULTI_APP_GET_INFOS, 1) { candidate ->
                candidate.parameterTypes[0] == Int::class.javaPrimitiveType &&
                    List::class.java.isAssignableFrom(candidate.returnType)
            }
        if (method == null) {
            OEnhanceLog.w("$label 缺少 getMultiAppInfos(int) 入口")
            return false
        }
        return runCatching {
                hookMethod(method).intercept { param ->
                    val original = param.callOriginal()
                    if (!session.isEffective(feature) || (param.args.getOrNull(0) as? Int) != 2) {
                        return@intercept original
                    }
                    val base = original as? List<*> ?: return@intercept original
                    val dataManager =
                        reflection.dataManagerInstance(param.instanceOrNull<Any>())
                            ?: return@intercept original
                    runCatching { listBuilder.augmentOtherApps(dataManager, base) }
                        .onFailure { error ->
                            OEnhanceLog.w("允许所有应用分身：补充分身列表失败", error)
                        }
                        .getOrDefault(base)
                }
                true
            }
            .onFailure { error -> OEnhanceLog.w("安装 $label#getMultiAppInfos Hook 失败", error) }
            .getOrDefault(false)
    }

    private fun installIsAllowedHook(configManagerClass: Class<*>): Boolean {
        val method =
            HostReflection.findMethod(configManagerClass, ColorOsTargets.MULTI_APP_IS_ALLOWED, 1) {
                    candidate ->
                candidate.parameterTypes[0] == String::class.java &&
                    candidate.returnType == Boolean::class.javaPrimitiveType
            }
        if (method == null) {
            OEnhanceLog.w("OplusMultiAppConfigManager 缺少 isAllowed(String) 入口")
            return false
        }
        return runCatching {
                hookMethod(method).intercept { param ->
                    if (!session.isEffective(feature)) {
                        return@intercept param.callOriginal()
                    }
                    val packageName = param.args.getOrNull(0) as? String
                    val configManager = param.instanceOrNull<Any>()
                    if (packageName.isNullOrBlank() || configManager == null) {
                        return@intercept param.callOriginal()
                    }
                    val related = reflection.isRelatedOrNull(configManager, packageName)
                        ?: return@intercept param.callOriginal()
                    if (related) {
                        param.callOriginal()
                    } else {
                        logApplied("放行分身准入 $packageName")
                        true
                    }
                }
                true
            }
            .onFailure { error ->
                OEnhanceLog.w("安装 OplusMultiAppConfigManager#isAllowed Hook 失败", error)
            }
            .getOrDefault(false)
    }

    private fun installLegacyIsAllowedHook(configManagerClass: Class<*>): Boolean {
        val method =
            HostReflection.findMethod(
                configManagerClass,
                ColorOsTargets.MULTI_APP_IS_ALLOWED,
                LEGACY_IS_ALLOWED_PARAMETER_COUNT,
            ) { candidate ->
                candidate.parameterTypes[0] == String::class.java &&
                    candidate.returnType == Boolean::class.javaPrimitiveType
            }
        if (method == null) {
            OEnhanceLog.w("OplusMultiAppConfigManager 缺少启动重建用 isAllowed 入口")
            return false
        }
        return runCatching {
                hookMethod(method).intercept { param ->
                    if (!session.isEffective(feature)) {
                        return@intercept param.callOriginal()
                    }
                    val packageName = param.args.getOrNull(0) as? String
                    val configManager = param.instanceOrNull<Any>()
                    if (packageName.isNullOrBlank() || configManager == null) {
                        return@intercept param.callOriginal()
                    }
                    val related = reflection.isRelatedOrNull(configManager, packageName)
                        ?: return@intercept param.callOriginal()
                    if (related) {
                        param.callOriginal()
                    } else {
                        logApplied("启动重建分身列表放行 $packageName")
                        true
                    }
                }
                true
            }
            .onFailure { error ->
                OEnhanceLog.w("安装 OplusMultiAppConfigManager#isAllowed(3参) Hook 失败", error)
            }
            .getOrDefault(false)
    }

    private fun installInstallExistingHook(managerServiceClass: Class<*>): Boolean {
        val method =
            HostReflection.findMethod(
                managerServiceClass,
                ColorOsTargets.MULTI_APP_INSTALL_EXISTING_AS_USER,
                2,
            ) { candidate ->
                candidate.parameterTypes[0] == Int::class.javaPrimitiveType &&
                    candidate.parameterTypes[1] == String::class.java &&
                    candidate.returnType == Void.TYPE
            }
        if (method == null) {
            OEnhanceLog.w("OplusMultiAppManagerService 缺少 installExistingPackageAsUser 入口")
            return false
        }
        return runCatching {
                hookMethod(method).intercept { param ->
                    if (!session.isEffective(feature)) {
                        return@intercept param.callOriginal()
                    }
                    val userId = param.args.getOrNull(0) as? Int
                    val packageName = param.args.getOrNull(1) as? String
                    val service = param.instanceOrNull<Any>()
                    if (userId == null || packageName.isNullOrBlank() || service == null) {
                        return@intercept param.callOriginal()
                    }
                    val handled =
                        runCatching { installer.handleInstallExisting(service, packageName, userId) }
                            .onFailure { error ->
                                OEnhanceLog.w(
                                    "允许所有应用分身：接管 $packageName 安装回调失败",
                                    error,
                                )
                            }
                            .getOrDefault(false)
                    if (handled) {
                        logApplied("接管分身安装回调 $packageName（user=$userId）")
                        null
                    } else {
                        param.callOriginal()
                    }
                }
                true
            }
            .onFailure { error ->
                OEnhanceLog.w(
                    "安装 OplusMultiAppManagerService#installExistingPackageAsUser Hook 失败",
                    error,
                )
            }
            .getOrDefault(false)
    }

    private fun logApplied(detail: String) {
        if (appliedLogged.compareAndSet(false, true)) {
            OEnhanceLog.i("允许所有应用分身已生效：$detail")
        } else {
            OEnhanceLog.d { "允许所有应用分身：$detail" }
        }
    }

    override fun onSettingsChanged(
        previous: EnhancementSettings?,
        current: EnhancementSettings,
    ) {
        val previousEnabled = previous?.isFeatureEnabled(feature) == true
        val currentEnabled = current.isFeatureEnabled(feature)
        if (previousEnabled == currentEnabled) return
        if (currentEnabled) {
            OEnhanceLog.i("允许所有应用分身已开启")
        } else {
            appliedLogged.set(false)
        }
    }

    override fun restoreNativeState() {
        appliedLogged.set(false)
        OEnhanceLog.i("允许所有应用分身已恢复系统原生列表与准入限制")
    }
}
