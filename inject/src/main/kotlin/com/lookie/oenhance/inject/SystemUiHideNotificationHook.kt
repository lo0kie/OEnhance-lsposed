package com.lookie.oenhance.inject

import android.app.NotificationManager
import android.content.Context
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.HideNotificationTarget
import com.lookie.oenhance.contract.OEnhanceLog
import java.util.concurrent.atomic.AtomicBoolean

private const val DND_ALERT_HELPER_CLASS =
    "com.oplus.systemui.statusbar.notification.helper.DndAlertHelper"
private const val DND_OPERATE_METHOD = "operateNotification"
private const val DND_NOTICE_CHANNEL_ID = "channel_dnd_notice"
private const val DND_NOTICE_ID = 0x2711
private const val SYSTEM_PROMPT_CONTROLLER_CLASS =
    "com.oplus.systemui.statusbar.controller.SystemPromptController"
private const val DEVELOPER_MODE_UPDATE_METHOD = "updateDeveloperMode"
private const val DEVELOPER_NOTICE_CHANNEL_ID = "INS"
private const val DEVELOPER_NOTICE_ID = 0x2712

internal class SystemUiHideNotificationHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec =
        FeatureSpec(EnhancementFeature.HIDE_SELECTED_NOTIFICATIONS)
    private val installedLogged = AtomicBoolean(false)

    @Volatile
    private var currentSettings = EnhancementSettings()

    override fun onHookHost() {
        currentSettings = session.snapshot()
        installDndNoticeHook()
        installDeveloperOptionsNoticeHook()
        cancelSelectedNotifications()
        if (installedLogged.compareAndSet(false, true)) {
            OEnhanceLog.i("隐藏选中通知 Hook 安装完成")
        }
    }

    override fun onSettingsChanged(
        previous: EnhancementSettings?,
        current: EnhancementSettings,
    ) {
        currentSettings = current
        OEnhanceLog.i(
            "隐藏选中通知设置更新：enabled=${current.hideSelectedNotificationsEnabled}, " +
                "dnd=${current.hideNotificationDndEnabled}, " +
                "developerOptions=${current.hideNotificationDeveloperOptionsEnabled}",
        )
        cancelSelectedNotifications()
    }

    override fun restoreNativeState() {
        currentSettings = EnhancementSettings()
    }

    private fun installDndNoticeHook() {
        val helperClass = loadClass(DND_ALERT_HELPER_CLASS)
        if (helperClass == null) {
            OEnhanceLog.w("未找到 ColorOS 免打扰通知控制器，保持原生通知行为")
            return
        }
        val operateMethod =
            HostReflection.findMethod(helperClass, DND_OPERATE_METHOD, parameterCount = 2) { method ->
                method.parameterTypes[0] == Int::class.javaPrimitiveType &&
                    method.parameterTypes[1] == Long::class.javaPrimitiveType &&
                    method.returnType == Void.TYPE
            }
        if (operateMethod == null) {
            OEnhanceLog.w("未找到免打扰通知更新入口，保持原生通知行为")
            return
        }
        hookMethod(operateMethod).intercept { param ->
            if (!shouldHide(currentSettings, HideNotificationTarget.DND_ENABLED)) {
                return@intercept param.callOriginal()
            }
            val zenMode = param.args.getOrNull(0) as? Int
            if (zenMode == null || zenMode == 0) {
                return@intercept param.callOriginal()
            }
            cancelNotification(
                helper = param.instanceOrNull<Any>(),
                contextField = "mContext",
                notificationId = DND_NOTICE_ID,
            )
            null
        }
    }

    private fun installDeveloperOptionsNoticeHook() {
        val controllerClass = loadClass(SYSTEM_PROMPT_CONTROLLER_CLASS)
        if (controllerClass == null) {
            OEnhanceLog.w("未找到 ColorOS 开发者选项通知控制器，保持原生通知行为")
            return
        }
        val updateMethod =
            HostReflection.findMethod(
                controllerClass,
                DEVELOPER_MODE_UPDATE_METHOD,
                parameterCount = 0,
            ) { method -> method.returnType == Void.TYPE }
        if (updateMethod == null) {
            OEnhanceLog.w("未找到开发者选项通知更新入口，保持原生通知行为")
            return
        }
        hookMethod(updateMethod).intercept { param ->
            if (
                !shouldHide(
                    currentSettings,
                    HideNotificationTarget.DEVELOPER_OPTIONS_ENABLED,
                )
            ) {
                return@intercept param.callOriginal()
            }
            cancelNotification(
                helper = param.instanceOrNull<Any>(),
                contextField = "context",
                notificationId = DEVELOPER_NOTICE_ID,
            )
            null
        }
    }

    private fun shouldHide(
        settings: EnhancementSettings,
        target: HideNotificationTarget,
    ): Boolean =
        settings.hideSelectedNotificationsEnabled &&
            settings.isHideNotificationTargetEnabled(target)

    private fun cancelSelectedNotifications() {
        if (shouldHide(currentSettings, HideNotificationTarget.DND_ENABLED)) {
            cancelNotification(
                helper = null,
                contextField = "mContext",
                notificationId = DND_NOTICE_ID,
            )
        }
        if (
            shouldHide(
                currentSettings,
                HideNotificationTarget.DEVELOPER_OPTIONS_ENABLED,
            )
        ) {
            cancelNotification(
                helper = null,
                contextField = "context",
                notificationId = DEVELOPER_NOTICE_ID,
            )
        }
    }

    private fun cancelNotification(
        helper: Any?,
        contextField: String,
        notificationId: Int,
    ) {
        val context =
            helper?.let { instance ->
                HostReflection.readField(instance, contextField) as? Context
            } ?: currentApplication()
        val manager =
            context?.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (manager == null) {
            OEnhanceLog.w("无法获取通知管理器，跳过已显示通知清理：id=$notificationId")
            return
        }
        runCatching { manager.cancel(null, notificationId) }
            .onFailure { error ->
                val channel =
                    if (notificationId == DND_NOTICE_ID) {
                        DND_NOTICE_CHANNEL_ID
                    } else {
                        DEVELOPER_NOTICE_CHANNEL_ID
                    }
                OEnhanceLog.w(
                    "清理已显示的 ColorOS 通知失败：id=$notificationId, channel=$channel",
                    error,
                )
            }
    }

    private fun loadClass(name: String): Class<*>? =
        runCatching { hostLoader.loadClass(name) }
            .onFailure { error ->
                OEnhanceLog.w("加载宿主类失败：$name", error)
            }
            .getOrNull()

    private fun currentApplication(): Context? =
        runCatching {
                hostLoader
                    .loadClass("android.app.ActivityThread")
                    .getMethod("currentApplication")
                    .invoke(null) as? Context
            }
            .getOrNull()
}
