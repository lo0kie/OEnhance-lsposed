package com.lookie.oenhance.inject

import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.normalizeNetworkSpeedRefreshIntervalMs
import java.util.concurrent.atomic.AtomicBoolean

internal class SystemUiNetworkSpeedRefreshHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.NETWORK_SPEED_REFRESH_1S)
    private val feature = com.lookie.oenhance.contract.EnhancementFeature.NETWORK_SPEED_REFRESH_1S

    override fun onHookHost() {
        val controllerClass =
            runCatching {
                    hostLoader.loadClass(
                        ColorOsTargets.SYSTEM_UI_NETWORK_SPEED_CONTROLLER,
                    )
                }
                .onFailure { OEnhanceLog.e("未找到 SystemUI 网速控制器", it) }
                .getOrNull()
                ?: return
        val scheduleUpdate =
            HostReflection.findMethod(
                controllerClass,
                ColorOsTargets.POST_UPDATE_NETWORK_SPEED_DELAY,
                parameterCount = 1,
            ) { method -> method.parameterTypes[0] == Long::class.javaPrimitiveType }
        if (scheduleUpdate == null) {
            OEnhanceLog.w("未找到 SystemUI 网速刷新调度入口")
            return
        }
        val applied = AtomicBoolean(false)
        hookMethod(scheduleUpdate).intercept { param ->
            val delay = param.args.getOrNull(0) as? Long
            if (delay == null || delay <= 0L) {
                return@intercept param.callOriginal()
            }
            val settings = session.snapshot()
            if (!settings.isFeatureEnabled(feature)) {
                return@intercept param.callOriginal()
            }
            val intervalMs =
                normalizeNetworkSpeedRefreshIntervalMs(
                    settings.networkSpeedRefreshIntervalMs,
                )
            if (applied.compareAndSet(false, true)) {
                OEnhanceLog.i("状态栏网速刷新间隔已调整为 $intervalMs 毫秒")
            }
            param.args[0] = intervalMs.toLong()
            param.callOriginal()
        }
        OEnhanceLog.i("状态栏网速刷新 Hook 安装完成")
    }

    override fun restoreNativeState() {
        OEnhanceLog.i("状态栏网速刷新已恢复系统原生间隔")
    }
}
