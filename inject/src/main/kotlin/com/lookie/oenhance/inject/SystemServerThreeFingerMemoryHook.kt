package com.lookie.oenhance.inject

import android.os.Bundle
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import java.util.concurrent.atomic.AtomicBoolean

internal class SystemServerThreeFingerMemoryHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY)
    private val feature = EnhancementFeature.DISABLE_THREE_FINGER_AI_MEMORY

    override fun onHookHost() {
        val strategyClass =
            runCatching {
                    hostLoader.loadClass(ColorOsTargets.SYSTEM_SERVER_THREE_FINGER_STRATEGY)
                }
                .onFailure { OEnhanceLog.e("未找到 system_server 三指手势策略类", it) }
                .getOrNull()
                ?: return
        val handleThreeSwipeUp =
            HostReflection.findMethod(
                strategyClass,
                ColorOsTargets.HANDLE_THREE_SWIPE_UP,
                parameterCount = 3,
            ) { method ->
                method.parameterTypes[0] == Int::class.javaPrimitiveType &&
                    method.parameterTypes[1] == Int::class.javaPrimitiveType &&
                    method.parameterTypes[2] == Bundle::class.java
            }
        if (handleThreeSwipeUp == null) {
            OEnhanceLog.w("三指手势策略缺少 handleThreeSwipeUp(int, int, Bundle) 入口")
            return
        }
        val blocked = AtomicBoolean(false)
        val readFailed = AtomicBoolean(false)
        val fallbackLogged = AtomicBoolean(false)
        val disabledLogged = AtomicBoolean(false)
        hookMethod(handleThreeSwipeUp).intercept { param ->
            val isTouchPad = (param.args.getOrNull(1) as? Int) == 1
            val settings =
                runCatching { session.snapshot() }
                    .onFailure { error ->
                        if (readFailed.compareAndSet(false, true)) {
                            OEnhanceLog.w(
                                "读取三指上滑小布记忆开关失败，保持原生行为",
                                error,
                            )
                        }
                    }
                    .getOrNull()
            val effective = settings?.isFeatureEnabled(feature) == true
            if (!effective || isTouchPad) {
                blocked.set(false)
                if (!effective && !isTouchPad && disabledLogged.compareAndSet(false, true)) {
                    OEnhanceLog.w(
                        "三指上滑小布记忆未生效：available=${session.isAvailable()}, " +
                            "feature=${settings?.disableThreeFingerAiMemoryEnabled}",
                    )
                }
                return@intercept param.callOriginal()
            }
            val instance = param.instanceOrNull<Any>()
            val supportsAimemory =
                instance?.let {
                    HostReflection.readField(
                        it,
                        ColorOsTargets.AIMEMORY_SUPPORT_FIELD,
                    )
                }
            val supportsFingerNote =
                instance?.let {
                    HostReflection.readField(
                        it,
                        ColorOsTargets.FINGER_NOTE_FEATURE_FIELD,
                    )
                }
            val supportsAiMemory = supportsAimemory == true && supportsFingerNote == true
            if (!supportsAiMemory) {
                if (fallbackLogged.compareAndSet(false, true)) {
                    OEnhanceLog.w(
                        "当前三指上滑未进入小布记忆分支，保持原生行为：" +
                            "aimemory=$supportsAimemory, fingerNote=$supportsFingerNote",
                    )
                }
                return@intercept param.callOriginal()
            }
            if (blocked.compareAndSet(false, true)) {
                OEnhanceLog.w("已拦截三指上滑小布记忆")
            }
            null
        }
        OEnhanceLog.w(
            "三指上滑小布记忆 Hook 安装完成：target=${strategyClass.name}#" +
                ColorOsTargets.HANDLE_THREE_SWIPE_UP,
        )
    }

    override fun restoreNativeState() {
        OEnhanceLog.i("三指上滑小布记忆已恢复系统原生手势")
    }
}
