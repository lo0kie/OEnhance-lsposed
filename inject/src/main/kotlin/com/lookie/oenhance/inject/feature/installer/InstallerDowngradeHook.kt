package com.lookie.oenhance.inject.feature.installer

import android.app.Activity
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.inject.ColorOsTargets
import com.lookie.oenhance.inject.HostReflection
import com.lookie.oenhance.inject.OEnhanceHooker
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean
import com.lookie.oenhance.inject.FeatureSpec

internal class InstallerDowngradeHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION)
    private val feature = EnhancementFeature.REMOVE_INSTALLER_DOWNGRADE_RESTRICTION
    private val applied = AtomicBoolean(false)
    private val failureLogged = AtomicBoolean(false)

    override fun onHookHost() {
        val activityClass =
            runCatching {
                    hostLoader.loadClass(ColorOsTargets.PACKAGE_INSTALLER_ACTIVITY)
                }
                .onFailure { OEnhanceLog.e("未找到 ColorOS 安装器 Activity", it) }
                .getOrNull()
                ?: return
        val showDialog = findShowDialogMethod(activityClass)
        val continueInstall = findContinueInstallMethod(activityClass)
        if (showDialog == null || continueInstall == null) {
            OEnhanceLog.w("未找到安装器降级限制入口")
            return
        }
        hookMethod(showDialog).intercept { param ->
            val dialogId = param.args.getOrNull(0) as? Int
            if (
                dialogId != ColorOsTargets.INSTALLER_DOWNGRADE_DIALOG_ID ||
                    !isEnabled()
            ) {
                return@intercept param.callOriginal()
            }
            val activity =
                param.instanceOrNull<Activity>() ?: run {
                    OEnhanceLog.w("降级对话框宿主不是 Activity，保留原生流程")
                    return@intercept param.callOriginal()
                }
            if (activity.isFinishing || activity.isDestroyed) {
                return@intercept param.callOriginal()
            }
            val bypassed =
                runCatching {
                        HostReflection.invoke(activity, continueInstall)
                        true
                    }
                    .onFailure {
                        OEnhanceLog.e("跳过安装器降级限制失败，保留原生流程", it)
                    }
                    .getOrDefault(false)
            if (bypassed) {
                if (applied.compareAndSet(false, true)) {
                    OEnhanceLog.i("已跳过安装器降级限制：继续由系统判定安装结果")
                }
                null
            } else {
                param.callOriginal()
            }
        }
        OEnhanceLog.i("安装器降级限制 Hook 安装完成")
    }

    private fun findShowDialogMethod(activityClass: Class<*>): Method? =
        HostReflection.findMethod(
            activityClass,
            ColorOsTargets.INSTALLER_SHOW_DIALOG,
            parameterCount = 1,
        ) { method ->
            method.parameterTypes[0] == Int::class.javaPrimitiveType &&
                method.returnType == Void.TYPE
        }

    private fun findContinueInstallMethod(activityClass: Class<*>): Method? =
        HostReflection.findMethod(
            activityClass,
            ColorOsTargets.INSTALLER_CONTINUE_INSTALL,
            parameterCount = 0,
        ) { method -> method.returnType == Void.TYPE }

    private fun isEnabled(): Boolean =
        try {
            session.isEffective(feature)
        } catch (error: Throwable) {
            if (failureLogged.compareAndSet(false, true)) {
                OEnhanceLog.w("读取安装器降级限制开关失败，保留原生行为", error)
            }
            false
        }

    override fun restoreNativeState() {
        OEnhanceLog.i("安装器降级安装已恢复系统原生限制")
    }
}
