package com.lookie.oenhance.inject

import android.content.Intent
import android.os.Bundle
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.SUBSYSTEM_PACKAGE
import java.util.concurrent.atomic.AtomicBoolean

internal class VpnNetworkWarningHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.REMOVE_VPN_NETWORK_WARNING)
    private val feature = com.lookie.oenhance.contract.EnhancementFeature.REMOVE_VPN_NETWORK_WARNING

    override fun onHookHost() {
        if (BuildConfig.DEBUG && packageName == SUBSYSTEM_PACKAGE) {
            VpnWarningSelfTest.schedule({ hostApplication }) { cleanup ->
                addCleanup(cleanup)
            }
        }
        val suppressed = AtomicBoolean(false)
        if (installServiceHook(suppressed)) {
            OEnhanceLog.i("VPN 网络警告 Hook 安装完成：入口=VpnMonitorService")
            return
        }
        if (installActivityStartHook(suppressed)) {
            OEnhanceLog.i("VPN 网络警告 Hook 安装完成：入口=ContextImpl.startActivity")
            return
        }
        OEnhanceLog.w("未找到 VPN 网络警告拦截入口，保持原生行为")
    }

    private fun installServiceHook(
        suppressed: AtomicBoolean,
    ): Boolean {
        val serviceClass =
            runCatching { hostLoader.loadClass(ColorOsTargets.VPN_MONITOR_SERVICE) }
                .getOrNull()
        if (serviceClass == null) {
            OEnhanceLog.d { "VpnMonitorService 不在宿主类加载器中，改用弹窗启动拦截" }
            return false
        }
        val showDialog =
            HostReflection.findMethod(
                serviceClass,
                ColorOsTargets.VPN_MONITOR_SHOW_DIALOG,
                parameterCount = 1,
            ) { method ->
                method.parameterTypes[0] == String::class.java
            }
        if (showDialog == null) {
            OEnhanceLog.w("VpnMonitorService 缺少 showNoInternetDialog 入口")
            return false
        }
        hookMethod(showDialog).intercept { param ->
            if (!session.isEffective(feature)) return@intercept param.callOriginal()
            logSuppressed(suppressed, "VpnMonitorService")
            null
        }
        return true
    }

    private fun installActivityStartHook(
        suppressed: AtomicBoolean,
    ): Boolean {
        val contextImplClass =
            runCatching { Class.forName(ColorOsTargets.CONTEXT_IMPL) }.getOrNull()
        if (contextImplClass == null) {
            OEnhanceLog.w("未找到 android.app.ContextImpl")
            return false
        }
        val startActivity =
            HostReflection.findMethod(
                contextImplClass,
                ColorOsTargets.CONTEXT_START_ACTIVITY,
                parameterCount = 2,
            ) { method ->
                method.parameterTypes[0] == Intent::class.java &&
                    method.parameterTypes[1] == Bundle::class.java
            }
        if (startActivity == null) {
            OEnhanceLog.w("ContextImpl 缺少 startActivity(Intent, Bundle) 入口")
            return false
        }
        hookMethod(startActivity).intercept { param ->
            val intent = param.args.getOrNull(0) as? Intent
            if (!isVpnWarningDialog(intent) || !session.isEffective(feature)) {
                return@intercept param.callOriginal()
            }
            logSuppressed(suppressed, "ContextImpl.startActivity")
            null
        }
        return true
    }

    private fun isVpnWarningDialog(intent: Intent?): Boolean {
        val component = intent?.component ?: return false
        return component.packageName == ColorOsTargets.VPN_MONITOR_DIALOG_PACKAGE &&
            component.className == ColorOsTargets.VPN_MONITOR_DIALOG_ACTIVITY
    }

    private fun logSuppressed(suppressed: AtomicBoolean, entry: String) {
        if (suppressed.compareAndSet(false, true)) {
            OEnhanceLog.i("已拦截 VPN 网络不可用警告弹窗：entry=$entry")
        }
    }

    override fun restoreNativeState() {
        OEnhanceLog.i("VPN 网络不可用警告已恢复系统原生提示")
    }
}
