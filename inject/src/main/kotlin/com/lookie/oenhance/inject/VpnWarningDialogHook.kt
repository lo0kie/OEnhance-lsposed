package com.lookie.oenhance.inject

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.lookie.oenhance.contract.OEnhanceLog
import java.util.concurrent.atomic.AtomicBoolean

internal class VpnWarningDialogHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.REMOVE_VPN_NETWORK_WARNING)
    private val feature = com.lookie.oenhance.contract.EnhancementFeature.REMOVE_VPN_NETWORK_WARNING

    override fun onHookHost() {
        val activityClass =
            runCatching {
                    hostLoader.loadClass(ColorOsTargets.VPN_MONITOR_DIALOG_ACTIVITY)
                }
                .onFailure { OEnhanceLog.e("未找到 VpnMonitorDialogActivity", it) }
                .getOrNull()
                ?: return
        val onCreate =
            HostReflection.findMethod(
                activityClass,
                ColorOsTargets.VPN_MONITOR_DIALOG_ON_CREATE,
                parameterCount = 1,
            ) { method -> method.parameterTypes[0] == Bundle::class.java }
        if (onCreate == null) {
            OEnhanceLog.w("VpnMonitorDialogActivity 缺少 onCreate 入口")
            return
        }
        val suppressed = AtomicBoolean(false)
        hookMethod(onCreate).intercept { param ->
            val activity = param.instanceOrNull<Activity>()
            if (activity == null || !session.isEffective(feature)) {
                return@intercept param.callOriginal()
            }
            val intent: Intent = activity.intent ?: return@intercept param.callOriginal()
            if (intent.extras == null) {
                return@intercept param.callOriginal()
            }
            intent.replaceExtras(null as Bundle?)
            if (suppressed.compareAndSet(false, true)) {
                OEnhanceLog.i("已拦截 VPN 网络不可用警告弹窗：entry=VpnMonitorDialogActivity")
            }
            val result = param.callOriginal()
            if (!activity.isFinishing) {
                OEnhanceLog.w("VpnMonitorDialogActivity 未按预期提前结束，主动关闭")
                activity.finish()
            }
            result
        }
        OEnhanceLog.i("VPN 网络警告 Hook 安装完成：入口=VpnMonitorDialogActivity")
    }

    override fun restoreNativeState() {
        OEnhanceLog.i("网络服务 VPN 警告弹窗已恢复系统原生提示")
    }
}
