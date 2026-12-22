package com.lookie.oenhance.inject

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import java.util.concurrent.atomic.AtomicBoolean

private const val RESET_DEBOUNCE_MS = 1500L

internal class SystemUiClockSecondsHook : OEnhanceHooker() {
    private val feature = EnhancementFeature.STATUS_BAR_SECONDS

    override fun onHookHost() {
        val controllerClass =
            runCatching {
                    hostLoader.loadClass(ColorOsTargets.SYSTEM_UI_CLOCK_CONTROLLER)
                }
                .onFailure { OEnhanceLog.e("未找到 SystemUI 时间显示控制器", it) }
                .getOrNull()
                ?: return
        val onUserOrModeChanged =
            HostReflection.findMethod(
                controllerClass,
                ColorOsTargets.ON_USER_OR_MODE_CHANGED,
                parameterCount = 3,
            ) { method ->
                method.parameterTypes[0] == Int::class.javaPrimitiveType &&
                    method.parameterTypes[1] == Int::class.javaPrimitiveType &&
                    method.parameterTypes[2] == Long::class.javaPrimitiveType
            }
        if (onUserOrModeChanged == null) {
            OEnhanceLog.w("未找到 SystemUI 时间模式切换入口")
            return
        }
        val mainHandler = Handler(Looper.getMainLooper())
        HotReloadResources.register {
            mainHandler.removeCallbacksAndMessages(null)
        }
        val resetPending = AtomicBoolean(false)
        val scheduleReset =
            Runnable {
                resetPending.set(false)
                if (!reader.isEffective(feature)) {
                    resetPersistentModeIfNeeded(hostLoader)
                }
            }
        hookMethod(onUserOrModeChanged).intercept { param ->
            val enabled = reader.isEffective(feature)
            if (!enabled && resetPending.compareAndSet(false, true)) {
                mainHandler.postDelayed(scheduleReset, RESET_DEBOUNCE_MS)
            }
            val userId = param.args.getOrNull(0) as? Int
            val mode = param.args.getOrNull(1) as? Int
            OEnhanceLog.d { "SystemUI 时间模式变化：userId=$userId, mode=$mode" }
            if (!enabled || userId == null || mode != ColorOsTargets.CLOCK_MODE_PERSISTENT) {
                return@intercept param.callOriginal()
            }
            val controller = param.instanceOrNull<Any>()
            val applied =
                runCatching {
                        if (controller == null) error("未找到时间控制器")
                        val repository =
                            HostReflection.readField(controller, ColorOsTargets.REPOSITORY_FIELD)
                                ?: error("未找到 ClockSecondsRepository")
                        val syncLegacy =
                            HostReflection.findMethod(
                                repository.javaClass,
                                ColorOsTargets.SYNC_LEGACY_CLOCK_SECONDS,
                                parameterCount = 2,
                            ) { method ->
                                method.parameterTypes[0] == Int::class.javaPrimitiveType &&
                                    method.parameterTypes[1] == Boolean::class.javaPrimitiveType
                            } ?: error("未找到 syncLegacyClockSeconds")
                        HostReflection.invoke(repository, syncLegacy, userId, true)
                        val cancelExpiry =
                            HostReflection.findMethod(
                                controller.javaClass,
                                ColorOsTargets.CANCEL_EXPIRY,
                                parameterCount = 0,
                            ) ?: error("未找到 cancelExpiryLocked")
                        HostReflection.invoke(controller, cancelExpiry)
                        if (
                            !HostReflection.writeField(
                                controller,
                                ColorOsTargets.LAST_APPLIED_USER_FIELD,
                                userId,
                            )
                        ) {
                            error("未找到 lastAppliedUserId")
                        }
                        if (
                            !HostReflection.writeField(
                                controller,
                                ColorOsTargets.LAST_APPLIED_MODE_FIELD,
                                mode,
                            )
                        ) {
                            error("未找到 lastAppliedMode")
                        }
                        true
                    }
                    .onFailure { OEnhanceLog.e("应用持续显示秒模式失败，回退原生逻辑", it) }
                    .getOrDefault(false)
            if (applied) null else param.callOriginal()
        }

        val longPress =
            HostReflection.findMethod(
                controllerClass,
                ColorOsTargets.TOGGLE_BY_LONG_PRESS,
                parameterCount = 1,
            ) { method ->
                method.parameterTypes[0] == String::class.java
            }
        if (longPress != null) {
            hookMethod(longPress).intercept { param ->
                if (!reader.isEffective(feature)) return@intercept param.callOriginal()
                val controller = param.instanceOrNull<Any>()
                val mode =
                    runCatching {
                            if (controller == null) return@runCatching null
                            val repository =
                                HostReflection.readField(controller, ColorOsTargets.REPOSITORY_FIELD)
                                    ?: return@runCatching null
                            val currentUserId =
                                HostReflection.findMethod(
                                    repository.javaClass,
                                    ColorOsTargets.CURRENT_USER_ID,
                                    parameterCount = 0,
                                ) ?: return@runCatching null
                            val userId =
                                HostReflection.invoke(repository, currentUserId) as? Int
                                    ?: return@runCatching null
                            val getMode =
                                HostReflection.findMethod(
                                    repository.javaClass,
                                    ColorOsTargets.GET_MODE,
                                    parameterCount = 1,
                                ) { method ->
                                    method.parameterTypes[0] == Int::class.javaPrimitiveType
                                } ?: return@runCatching null
                            HostReflection.invoke(repository, getMode, userId) as? Int
                        }
                        .getOrNull()
                if (mode == ColorOsTargets.CLOCK_MODE_PERSISTENT) {
                    OEnhanceLog.d { "SystemUI 长按切换已拦截：持续显示秒模式" }
                    null
                } else {
                    param.callOriginal()
                }
            }
        } else {
            OEnhanceLog.w("未找到 SystemUI 长按切换入口，保持原生行为")
        }

        OEnhanceLog.i("SystemUI 时间显示 Hook 安装完成")
    }

    private fun resetPersistentModeIfNeeded(loader: ClassLoader) {
        runCatching {
                val application = currentApplication(loader) ?: return@runCatching
                val resolver = application.contentResolver
                val mode =
                    Settings.Secure.getInt(
                        resolver,
                        ColorOsTargets.CLOCK_SECONDS_MODE,
                        ColorOsTargets.CLOCK_MODE_OFF,
                    )
                if (mode != ColorOsTargets.CLOCK_MODE_PERSISTENT) {
                    OEnhanceLog.d { "无需恢复：当前不是持续显示秒模式" }
                    return@runCatching
                }
                Settings.Secure.putInt(
                    resolver,
                    ColorOsTargets.CLOCK_SECONDS_MODE,
                    ColorOsTargets.CLOCK_MODE_OFF,
                )
                Settings.Secure.putLong(resolver, ColorOsTargets.CLOCK_SECONDS_DEADLINE, 0L)
                Settings.Secure.putInt(resolver, ColorOsTargets.CLOCK_SECONDS_LEGACY, 0)
                OEnhanceLog.i("功能已关闭，恢复状态栏时间原生显示")
            }
            .onFailure { OEnhanceLog.w("恢复状态栏时间原生显示失败", it) }
    }

    private fun currentApplication(loader: ClassLoader): Context? =
        runCatching {
                loader
                    .loadClass("android.app.ActivityThread")
                    .getMethod("currentApplication")
                    .invoke(null) as? Context
            }
            .getOrNull()
}
