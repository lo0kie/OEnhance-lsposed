package com.lookie.oenhance.inject

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.HideNotificationTarget
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.SYSTEM_UI_PACKAGE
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
private const val POWER_NOTIFICATION_WARNINGS_CLASS =
    "com.oplus.systemui.statusbar.notification.power.OplusPowerNotificationWarnings"
private const val SHOW_CHARGE_ERROR_DIALOG_METHOD = "showChargeErrorDialog"
private const val CHARGE_COMPLETE_NOTIFICATION_TYPE = 7
private const val CHARGE_COMPLETE_NOTICE_CHANNEL_ID = "BAT"
private const val CHARGE_COMPLETE_NOTICE_ID = 0x2716
private const val CHARGE_COMPLETE_TITLE_RESOURCE = "oplus_charging_full_title"
private const val CHARGE_COMPLETE_CONTENT_RESOURCE = "oplus_charging_full_content"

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
        installChargeCompleteNoticeHook()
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
                "developerOptions=${current.hideNotificationDeveloperOptionsEnabled}, " +
                "chargeComplete=${current.hideNotificationChargeCompleteEnabled}",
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

    private fun installChargeCompleteNoticeHook() {
        val warningsClass = loadClass(POWER_NOTIFICATION_WARNINGS_CLASS)
        if (warningsClass == null) {
            OEnhanceLog.w("未找到 ColorOS 充电完成通知控制器，保持原生通知行为")
            return
        }
        val showMethod =
            HostReflection.findMethod(
                warningsClass,
                SHOW_CHARGE_ERROR_DIALOG_METHOD,
                parameterCount = 1,
            ) { method ->
                method.parameterTypes[0] == Int::class.javaPrimitiveType &&
                    method.returnType == Void.TYPE
            }
        if (showMethod == null) {
            OEnhanceLog.w("未找到充电完成通知入口，保持原生通知行为")
            return
        }
        hookMethod(showMethod).intercept { param ->
            if (
                !shouldHide(
                    currentSettings,
                    HideNotificationTarget.CHARGE_COMPLETE,
                )
            ) {
                return@intercept param.callOriginal()
            }
            val type = param.args.getOrNull(0) as? Int
            if (type != CHARGE_COMPLETE_NOTIFICATION_TYPE) {
                return@intercept param.callOriginal()
            }
            cancelDisplayedChargeCompleteNotification()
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
        if (shouldHide(currentSettings, HideNotificationTarget.CHARGE_COMPLETE)) {
            cancelDisplayedChargeCompleteNotification()
        }
    }

    private fun cancelDisplayedChargeCompleteNotification() {
        val context = currentApplication()
        val manager =
            context?.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val displayed =
            context?.let { currentContext ->
                manager?.let { managerInstance ->
                    isChargeCompleteDisplayed(currentContext, managerInstance)
                }
            }
        if (displayed == null) {
            OEnhanceLog.w("无法读取充电完成通知状态，跳过已显示通知清理")
        } else if (displayed && manager != null) {
            cancelNotification(
                helper = null,
                contextField = "",
                notificationId = CHARGE_COMPLETE_NOTICE_ID,
            )
        }
    }

    private fun isChargeCompleteDisplayed(
        context: Context,
        manager: NotificationManager,
    ): Boolean? {
        val title = chargeCompleteString(context, CHARGE_COMPLETE_TITLE_RESOURCE)
        val content = chargeCompleteString(context, CHARGE_COMPLETE_CONTENT_RESOURCE)
        val activeNotifications = runCatching { manager.activeNotifications }.getOrNull()
        if (title == null || content == null || activeNotifications == null) {
            return null
        }
        return activeNotifications.any { status ->
            if (status.id != CHARGE_COMPLETE_NOTICE_ID || status.tag != null) {
                return@any false
            }
            val extras = status.notification.extras
            if (extras == null) {
                return@any false
            }
            extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() == title &&
                extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() == content
        }
    }

    private fun chargeCompleteString(
        context: Context,
        resourceName: String,
    ): String? {
        val resources = context.resources
        var id = resources.getIdentifier(resourceName, "string", context.packageName)
        if (id == 0 && context.packageName != SYSTEM_UI_PACKAGE) {
            id = resources.getIdentifier(resourceName, "string", SYSTEM_UI_PACKAGE)
        }
        if (id == 0) return null
        return runCatching { context.getString(id) }.getOrNull()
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
                    when (notificationId) {
                        DND_NOTICE_ID -> DND_NOTICE_CHANNEL_ID
                        DEVELOPER_NOTICE_ID -> DEVELOPER_NOTICE_CHANNEL_ID
                        CHARGE_COMPLETE_NOTICE_ID -> CHARGE_COMPLETE_NOTICE_CHANNEL_ID
                        else -> "unknown"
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
