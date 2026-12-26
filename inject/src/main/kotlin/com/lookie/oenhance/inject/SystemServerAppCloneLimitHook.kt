package com.lookie.oenhance.inject

import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import java.util.concurrent.atomic.AtomicBoolean

internal class SystemServerAppCloneLimitHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec =
        FeatureSpec(EnhancementFeature.REMOVE_APP_CLONE_LIMIT)
    private val feature = EnhancementFeature.REMOVE_APP_CLONE_LIMIT
    private val appliedLogged = AtomicBoolean(false)

    override fun onHookHost() {
        val managerClass =
            runCatching { hostLoader.loadClass(ColorOsTargets.MULTI_APP_CONFIG_MANAGER) }
                .onFailure { OEnhanceLog.e("未找到应用分身上限配置类 OplusMultiAppConfigManager", it) }
                .getOrNull()
        if (managerClass == null) {
            OEnhanceLog.w("应用分身上限配置类不可用，继续尝试服务入口")
        } else {
            installConfigManagerHook(managerClass)
        }
        installManagerServiceHook()
    }

    private fun installConfigManagerHook(managerClass: Class<*>) {
        val getMaxCloneUserNum =
            HostReflection.findMethod(
                managerClass,
                ColorOsTargets.MULTI_APP_GET_MAX_CLONE_USER_NUM,
                parameterCount = 0,
            ) { method -> method.returnType == Int::class.javaPrimitiveType }
        if (getMaxCloneUserNum == null) {
            OEnhanceLog.w("应用分身上限缺少 getMaxCloneUserNum() 入口")
            return
        }
        val installed =
            runCatching {
                    hookMethod(getMaxCloneUserNum).intercept { param ->
                        if (!session.isEffective(feature)) {
                            return@intercept param.callOriginal()
                        }
                        val original = param.callOriginal() as? Int ?: 0
                        if (original <= 0 ||
                            original >= ColorOsTargets.MULTI_APP_MAX_CLONE_USER_NUM
                        ) {
                            return@intercept original
                        }
                        logApplied(original)
                        ColorOsTargets.MULTI_APP_MAX_CLONE_USER_NUM
                    }
                    true
                }
                .onFailure { error ->
                    OEnhanceLog.w("安装应用分身上限 Hook 失败", error)
                }
                .getOrDefault(false)
        if (installed) {
            OEnhanceLog.i("应用分身上限 Hook 安装完成：OplusMultiAppConfigManager#getMaxCloneUserNum")
        }
    }

    /**
     * OplusMultiAppManagerService 的公开入口也可能直接读自己的 mConfigManager；
     * 若 getMaxCloneUserNum 被 AOT 内联，只 hook 配置类不会生效。
     * 同时把 isValidMultiAppUserId(990..999) 直接放行，确保创建/校验链一致。
     */
    private fun installManagerServiceHook() {
        val serviceClass =
            runCatching { hostLoader.loadClass(ColorOsTargets.MULTI_APP_MANAGER_SERVICE) }
                .onFailure { OEnhanceLog.e("未找到应用分身管理服务 OplusMultiAppManagerService", it) }
                .getOrNull()
                ?: return
        val getMaxCloneUserNum =
            HostReflection.findMethod(
                serviceClass,
                ColorOsTargets.MULTI_APP_GET_MAX_CLONE_USER_NUM,
                parameterCount = 0,
            ) { method -> method.returnType == Int::class.javaPrimitiveType }
        if (getMaxCloneUserNum != null) {
            runCatching {
                    hookMethod(getMaxCloneUserNum).intercept { param ->
                        if (!session.isEffective(feature)) {
                            return@intercept param.callOriginal()
                        }
                        val original = param.callOriginal() as? Int ?: 0
                        if (original <= 0 ||
                            original >= ColorOsTargets.MULTI_APP_MAX_CLONE_USER_NUM
                        ) {
                            return@intercept original
                        }
                        logApplied(original)
                        ColorOsTargets.MULTI_APP_MAX_CLONE_USER_NUM
                    }
                }
                .onFailure { OEnhanceLog.w("安装 OplusMultiAppManagerService.getMaxCloneUserNum Hook 失败", it) }
        }
        val isValidUser =
            HostReflection.findMethod(
                serviceClass,
                ColorOsTargets.MULTI_APP_IS_VALID_USER,
                parameterCount = 1,
            ) { method ->
                method.parameterTypes[0] == Int::class.javaPrimitiveType &&
                    method.returnType == Boolean::class.javaPrimitiveType
            }
        if (isValidUser != null) {
            runCatching {
                    hookMethod(isValidUser).intercept { param ->
                        val original = param.callOriginal() as? Boolean ?: false
                        if (!session.isEffective(feature)) {
                            return@intercept original
                        }
                        val userId = param.args.getOrNull(0) as? Int
                        if (userId != null &&
                            userId in ColorOsTargets.MULTI_APP_CLONE_USER_MIN..
                                ColorOsTargets.MULTI_APP_CLONE_USER_MAX
                        ) {
                            true
                        } else {
                            original
                        }
                    }
                }
                .onFailure { OEnhanceLog.w("安装 OplusMultiAppManagerService.isValidMultiAppUserId Hook 失败", it) }
        }
        OEnhanceLog.i("应用分身上限服务入口 Hook 已安装：OplusMultiAppManagerService")
    }

    private fun logApplied(original: Int) {
        if (appliedLogged.compareAndSet(false, true)) {
            OEnhanceLog.i(
                "应用分身上限已解除：getMaxCloneUserNum=" +
                    "$original -> ${ColorOsTargets.MULTI_APP_MAX_CLONE_USER_NUM}",
            )
        }
    }

    override fun restoreNativeState() {
        OEnhanceLog.i("应用分身上限已恢复系统原生限制")
    }
}
