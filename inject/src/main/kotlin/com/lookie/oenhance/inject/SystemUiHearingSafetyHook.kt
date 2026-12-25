package com.lookie.oenhance.inject

import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean

internal class SystemUiHearingSafetyHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER)
    private val feature = EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER
    private val applied = AtomicBoolean(false)
    private val failureLogged = AtomicBoolean(false)

    override fun onHookHost() {
        var found = 0
        var installed = 0
        val targets =
            listOf(
                    ColorOsTargets.SYSTEM_UI_VOLUME_CONTROLLER to
                        ColorOsTargets.SYSTEM_UI_DISPLAY_SAFE_VOLUME_WARNING,
                    ColorOsTargets.SYSTEM_UI_SAFETY_WARNING_REPOSITORY to
                        ColorOsTargets.SYSTEM_UI_SHOW_SAFETY_WARNING,
                )
                .mapNotNull { (className, methodName) ->
                    val type =
                        runCatching { hostLoader.loadClass(className) }
                            .onFailure {
                                OEnhanceLog.w("未找到 SystemUI 听力安全类：$className", it)
                            }
                            .getOrNull() ?: return@mapNotNull null
                    val method =
                        HostReflection.findMethod(type, methodName, parameterCount = 1) {
                            candidate ->
                            candidate.parameterTypes[0] == Int::class.javaPrimitiveType &&
                                candidate.returnType == Void.TYPE
                        } ?: return@mapNotNull null
                    Triple(type, method, "$className#$methodName")
                }

        for ((_, method, label) in targets) {
            found += 1
            if (installWarningHook(method, label)) {
                installed += 1
            }
        }

        when {
            found == 0 -> {
                OEnhanceLog.w("未找到 SystemUI 听力安全入口，功能保持原生行为")
            }

            installed != found -> {
                OEnhanceLog.w("SystemUI 听力安全 Hook 只安装 $installed/$found 个")
            }

            else -> {
                OEnhanceLog.i("SystemUI 听力安全 Hook 安装完成：$installed 个入口")
            }
        }
    }

    private fun installWarningHook(
        method: Method,
        label: String,
    ): Boolean =
        runCatching {
                hookMethod(method).intercept { param ->
                    if (!isEnabled(label)) return@intercept param.callOriginal()
                    if (applied.compareAndSet(false, true)) {
                        OEnhanceLog.i("已拦截 SystemUI 听力安全弹窗：entry=$label")
                    }
                    null
                }
                true
            }
            .onFailure { error ->
                OEnhanceLog.w("安装 SystemUI 听力安全 Hook 失败：$label", error)
            }
            .getOrDefault(false)

    private fun isEnabled(label: String): Boolean =
        try {
            session.isEffective(feature)
        } catch (error: Throwable) {
            if (failureLogged.compareAndSet(false, true)) {
                OEnhanceLog.w("读取 SystemUI 听力安全开关失败，保持宿主原生行为：$label", error)
            }
            false
        }

    override fun restoreNativeState() {
        OEnhanceLog.i("SystemUI 听力安全提醒已恢复系统原生行为")
    }
}
