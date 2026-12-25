package com.lookie.oenhance.inject

import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean

internal class SystemServerHearingSafetyHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER)
    private val feature = EnhancementFeature.REMOVE_HEARING_SAFETY_REMINDER
    private val applied = AtomicBoolean(false)
    private val failureLogged = AtomicBoolean(false)

    override fun onHookHost() {
        val loader = hostLoader
        var found = 0
        var installed = 0

        val soundDoseHelper =
            loadHostClass(loader, ColorOsTargets.SOUND_DOSE_HELPER, "听力安全策略")
        if (soundDoseHelper != null) {
            val booleanTargets =
                listOfNotNull(
                    findBooleanMethod(
                        soundDoseHelper,
                        ColorOsTargets.CHECK_SAFE_MEDIA_VOLUME,
                        3,
                    )?.let { it to ColorOsTargets.CHECK_SAFE_MEDIA_VOLUME },
                    findBooleanMethod(
                        soundDoseHelper,
                        ColorOsTargets.WILL_DISPLAY_SAFE_VOLUME_WARNING,
                        4,
                    )?.let { it to "${ColorOsTargets.WILL_DISPLAY_SAFE_VOLUME_WARNING}/4" },
                    findBooleanMethod(
                        soundDoseHelper,
                        ColorOsTargets.WILL_DISPLAY_SAFE_VOLUME_WARNING,
                        5,
                    )?.let { it to "${ColorOsTargets.WILL_DISPLAY_SAFE_VOLUME_WARNING}/5" },
                    findBooleanMethod(
                        soundDoseHelper,
                        ColorOsTargets.RAISE_VOLUME_DISPLAY_SAFE_MEDIA_VOLUME,
                        4,
                    )?.let {
                        it to ColorOsTargets.RAISE_VOLUME_DISPLAY_SAFE_MEDIA_VOLUME
                    },
                )
            for ((method, label) in booleanTargets) {
                found += 1
                if (installBooleanFalseHook(method, label)) {
                    installed += 1
                }
            }

            val voidTargets =
                listOfNotNull(
                    findVoidStringMethod(
                        soundDoseHelper,
                        ColorOsTargets.ENFORCE_SAFE_MEDIA_VOLUME_IF_ACTIVE,
                    )?.let {
                        it to ColorOsTargets.ENFORCE_SAFE_MEDIA_VOLUME_IF_ACTIVE
                    },
                    findVoidStringMethod(
                        soundDoseHelper,
                        ColorOsTargets.ENFORCE_SAFE_MEDIA_VOLUME,
                    )?.let { it to ColorOsTargets.ENFORCE_SAFE_MEDIA_VOLUME },
                )
            for ((method, label) in voidTargets) {
                found += 1
                if (installVoidSkipHook(method, label)) {
                    installed += 1
                }
            }

            val safeIndexMethod =
                HostReflection.findMethod(
                    soundDoseHelper,
                    ColorOsTargets.GET_SAFE_MEDIA_VOLUME_INDEX,
                    parameterCount = 1,
                ) { method ->
                    method.parameterTypes[0] == Int::class.javaPrimitiveType &&
                        method.returnType == Int::class.javaPrimitiveType
                }
            if (safeIndexMethod != null) {
                found += 1
                if (
                    installReturnValueHook(
                        method = safeIndexMethod,
                        label = ColorOsTargets.GET_SAFE_MEDIA_VOLUME_INDEX,
                        value = -1,
                    )
                ) {
                    installed += 1
                }
            }
        }

        val audioServiceExt =
            loadHostClass(
                loader,
                ColorOsTargets.AUDIO_SERVICE_EXT_IMPL,
                "音频服务扩展",
            )
        if (audioServiceExt != null) {
            val passthroughTargets =
                listOfNotNull(
                    findBooleanIntReturningIntMethod(
                        audioServiceExt,
                        ColorOsTargets.GET_A2DP_VOLUME,
                    )?.let { it to ColorOsTargets.GET_A2DP_VOLUME },
                    findBooleanIntReturningIntMethod(
                        audioServiceExt,
                        ColorOsTargets.GET_BLE_VOLUME,
                    )?.let { it to ColorOsTargets.GET_BLE_VOLUME },
                )
            for ((method, label) in passthroughTargets) {
                found += 1
                if (installRawVolumeHook(method, label)) {
                    installed += 1
                }
            }
        }

        val volumeController =
            loadHostClass(
                loader,
                ColorOsTargets.AUDIO_SERVICE_VOLUME_CONTROLLER,
                "系统音量警告控制器",
            )
        val postWarning =
            volumeController?.let { type ->
                findVoidIntMethod(type, ColorOsTargets.POST_DISPLAY_SAFE_VOLUME_WARNING)
            }
        if (postWarning != null) {
            found += 1
            if (
                installVoidSkipHook(
                    postWarning,
                    ColorOsTargets.POST_DISPLAY_SAFE_VOLUME_WARNING,
                )
            ) {
                installed += 1
            }
        }

        when {
            found == 0 -> {
                OEnhanceLog.w("未找到听力安全提醒入口，功能保持原生行为")
            }

            installed != found -> {
                OEnhanceLog.w("听力安全 Hook 只安装 $installed/$found 个")
            }

            else -> {
                OEnhanceLog.i("听力安全 Hook 安装完成：$installed 个系统框架入口")
            }
        }
    }

    private fun installBooleanFalseHook(
        method: Method,
        label: String,
    ): Boolean =
        runCatching {
                hookMethod(method).intercept { param ->
                    if (!isEnabled(label)) return@intercept param.callOriginal()
                    logApplied(label)
                    false
                }
                true
            }
            .onFailure { error ->
                OEnhanceLog.w("安装听力安全拦截 Hook 失败：$label", error)
            }
            .getOrDefault(false)

    private fun installVoidSkipHook(
        method: Method,
        label: String,
    ): Boolean =
        runCatching {
                hookMethod(method).intercept { param ->
                    if (!isEnabled(label)) return@intercept param.callOriginal()
                    logApplied(label)
                    null
                }
                true
            }
            .onFailure { error ->
                OEnhanceLog.w("安装听力安全跳过 Hook 失败：$label", error)
            }
            .getOrDefault(false)

    private fun installReturnValueHook(
        method: Method,
        label: String,
        value: Int,
    ): Boolean =
        runCatching {
                hookMethod(method).intercept { param ->
                    if (!isEnabled(label)) return@intercept param.callOriginal()
                    logApplied(label)
                    value
                }
                true
            }
            .onFailure { error ->
                OEnhanceLog.w("安装听力安全音量上限 Hook 失败：$label", error)
            }
            .getOrDefault(false)

    private fun installRawVolumeHook(
        method: Method,
        label: String,
    ): Boolean =
        runCatching {
                hookMethod(method).intercept { param ->
                    if (!isEnabled(label)) return@intercept param.callOriginal()
                    val volume = param.args.getOrNull(1) as? Int
                    if (volume == null) return@intercept param.callOriginal()
                    logApplied(label)
                    volume
                }
                true
            }
            .onFailure { error ->
                OEnhanceLog.w("安装蓝牙听力安全 Hook 失败：$label", error)
            }
            .getOrDefault(false)

    private fun isEnabled(label: String): Boolean =
        try {
            session.isEffective(feature)
        } catch (error: Throwable) {
            if (failureLogged.compareAndSet(false, true)) {
                OEnhanceLog.w("读取听力安全提醒开关失败，保持宿主原生行为：$label", error)
            }
            false
        }

    private fun logApplied(label: String) {
        if (applied.compareAndSet(false, true)) {
            OEnhanceLog.i("已移除听力安全提醒：entry=$label")
        }
    }

    private fun findBooleanMethod(
        type: Class<*>,
        name: String,
        parameterCount: Int,
    ): Method? =
        HostReflection.findMethod(type, name, parameterCount) { method ->
            method.returnType == Boolean::class.javaPrimitiveType
        }

    private fun findVoidStringMethod(
        type: Class<*>,
        name: String,
    ): Method? =
        HostReflection.findMethod(type, name, parameterCount = 1) { method ->
            method.parameterTypes[0] == String::class.java &&
                method.returnType == Void.TYPE
        }

    private fun findVoidIntMethod(
        type: Class<*>,
        name: String,
    ): Method? =
        HostReflection.findMethod(type, name, parameterCount = 1) { method ->
            method.parameterTypes[0] == Int::class.javaPrimitiveType &&
                method.returnType == Void.TYPE
        }

    private fun findBooleanIntReturningIntMethod(
        type: Class<*>,
        name: String,
    ): Method? =
        HostReflection.findMethod(type, name, parameterCount = 2) { method ->
            method.parameterTypes[0] == Boolean::class.javaPrimitiveType &&
                method.parameterTypes[1] == Int::class.javaPrimitiveType &&
                method.returnType == Int::class.javaPrimitiveType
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
        OEnhanceLog.i("系统框架听力安全提醒已恢复系统原生行为")
    }
}
