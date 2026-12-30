package com.lookie.oenhance.inject

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.ContextWrapper
import android.content.DialogInterface
import android.os.CountDownTimer
import android.widget.Button
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.RemoveCountdownTarget
import java.lang.reflect.Modifier
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 移除手机管家「要加入白名单吗？」确认弹窗的倒计时。
 *
 * 手机管家通过 DialogCrossActivity 以 StartType.COUNTDOWN 弹出确认框，并在
 * 弹窗显示回调里把确认按钮置灰、启动 6 秒 CountDownTimer。不同版本的计时器
 * 与监听器类已被重构或 R8 混淆（17.11.3 为 initCountdown + onResume lambda，
 * 17.12.1 为 oj1/ej1/dj1），但两版都会为 DialogCrossActivity 的弹窗调用
 * Dialog.setOnShowListener。因此这里统一挂系统 Dialog#setOnShowListener：
 * 识别出持有倒计时计时器的 DialogCrossActivity 弹窗后，用替代的 OnShow
 * 监听器直接还原倒计时结束后的原生按钮状态（可点击、文案「继续」、原生文字
 * 颜色），不执行原监听器，从而不置灰按钮也不启动计时器；弹窗布局、材质效果
 * 与加入白名单确认回调保持原生。
 */
internal class PhoneManagerRemoveCountdownHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec =
        FeatureSpec(EnhancementFeature.REMOVE_COUNTDOWN)
    private val failureLogged = AtomicBoolean(false)

    override fun onHookHost() {
        val activityClass =
            runCatching { hostLoader.loadClass(DIALOG_CROSS_ACTIVITY) }
                .onFailure {
                    OEnhanceLog.w("未找到手机管家跨进程弹窗类，保留原生倒计时", it)
                }
                .getOrNull()
                ?: return
        val setOnShowListener =
            runCatching {
                    Dialog::class.java.getDeclaredMethod(
                        "setOnShowListener",
                        DialogInterface.OnShowListener::class.java,
                    )
                }
                .onFailure {
                    OEnhanceLog.w("未找到系统弹窗 OnShow 监听入口，保留原生倒计时", it)
                }
                .getOrNull()
                ?: return
        hookMethod(setOnShowListener).intercept { param ->
            val original =
                param.args.getOrNull(0) as? DialogInterface.OnShowListener
                    ?: return@intercept param.callOriginal()
            val dialog =
                param.instanceOrNull<Dialog>()
                    ?: return@intercept param.callOriginal()
            if (!isEnabled()) {
                return@intercept param.callOriginal()
            }
            val activity =
                findDialogCrossActivity(dialog.context, activityClass)
                    ?: return@intercept param.callOriginal()
            if (!hasCountdownTimer(activity)) {
                return@intercept param.callOriginal()
            }
            param.args[0] = replaceCountdownShowListener(original)
            param.callOriginal()
        }
        OEnhanceLog.i("手机管家白名单确认倒计时 Hook 安装完成")
    }

    private fun replaceCountdownShowListener(
        original: DialogInterface.OnShowListener,
    ): DialogInterface.OnShowListener =
        object : DialogInterface.OnShowListener {
            override fun onShow(shown: DialogInterface) {
                if (!isEnabled()) {
                    original.onShow(shown)
                    return
                }
                val dialog = shown as? Dialog
                val confirmButton = dialog?.findViewById<Button>(android.R.id.button1)
                val context = dialog?.context
                if (context == null || confirmButton == null) {
                    original.onShow(shown)
                    return
                }
                applyCountdownFinishedState(context, confirmButton)
            }
        }

    private fun applyCountdownFinishedState(
        context: Context,
        confirmButton: Button,
    ) {
        confirmButton.isEnabled = true
        val resumeText = resolveStringResource(context, STRING_RESUME)
        if (resumeText != null) {
            confirmButton.text = resumeText
        } else {
            OEnhanceLog.w("未找到手机管家继续按钮文案资源，仅恢复按钮可点击")
        }
        val resumeTextColor =
            resolveColorStateList(context, COLOR_CONFIRM_ADD_TO_ALLOWLIST)
        if (resumeTextColor != null) {
            confirmButton.setTextColor(resumeTextColor)
        } else {
            OEnhanceLog.w("未找到手机管家继续按钮文字颜色资源")
        }
        OEnhanceLog.i("已移除手机管家「添加到白名单」确认倒计时")
    }

    private fun findDialogCrossActivity(
        context: Context?,
        activityClass: Class<*>,
    ): Activity? {
        var current = context
        repeat(MAX_CONTEXT_WRAPPER_DEPTH) {
            if (current == null) return null
            if (activityClass.isInstance(current)) {
                return current as? Activity
            }
            current = (current as? ContextWrapper)?.baseContext
        }
        return null
    }

    private fun hasCountdownTimer(activity: Activity): Boolean {
        var type: Class<*>? = activity.javaClass
        while (type != null && type != Any::class.java) {
            val fields =
                runCatching { type.declaredFields.toList() }
                    .getOrDefault(emptyList())
            val found =
                fields.any { field ->
                    !Modifier.isStatic(field.modifiers) &&
                        CountDownTimer::class.java.isAssignableFrom(field.type) &&
                        runCatching {
                                field.isAccessible = true
                                field.get(activity) is CountDownTimer
                            }
                            .getOrDefault(false)
                }
            if (found) return true
            type = type.superclass
        }
        return false
    }

    private fun resolveStringResource(context: Context, name: String): String? {
        val id =
            resolveResourceId(context, RES_TYPE_STRING, name, STRING_RESOURCE_CLASSES)
                ?: return null
        return runCatching { context.getString(id) }.getOrNull()
    }

    private fun resolveColorStateList(context: Context, name: String) =
        resolveResourceId(context, RES_TYPE_COLOR, name, COLOR_RESOURCE_CLASSES)
            ?.let { id ->
                runCatching { context.getColorStateList(id) }.getOrNull()
            }

    private fun resolveResourceId(
        context: Context,
        type: String,
        name: String,
        fallbackClasses: List<String>,
    ): Int? {
        val fromResources =
            runCatching {
                    val resources = context.resources
                    val packages =
                        listOf(context.packageName, PHONE_MANAGER_PACKAGE)
                            .filter { it.isNotBlank() }
                            .distinct()
                    packages
                        .asSequence()
                        .map { pkg -> resources.getIdentifier(name, type, pkg) }
                        .firstOrNull { id -> id != 0 }
                }
                .getOrNull()
        if (fromResources != null && fromResources != 0) return fromResources
        return fallbackClasses.firstNotNullOfOrNull { className ->
            runCatching {
                    hostLoader.loadClass(className).getField(name).getInt(null)
                }
                .getOrNull()
                ?.takeIf { id -> id != 0 }
        }
    }

    private fun isEnabled(): Boolean =
        try {
            session.isEffective(EnhancementFeature.REMOVE_COUNTDOWN) &&
                session
                    .snapshot()
                    .isRemoveCountdownTargetEnabled(
                        RemoveCountdownTarget.PHONE_MANAGER_ALLOWLIST,
                    )
        } catch (error: Throwable) {
            if (failureLogged.compareAndSet(false, true)) {
                OEnhanceLog.w("读取移除倒计时开关失败，保留原生倒计时", error)
            }
            false
        }

    override fun restoreNativeState() {
        OEnhanceLog.i("手机管家白名单确认已恢复原生倒计时")
    }

    private companion object {
        const val DIALOG_CROSS_ACTIVITY =
            "com.oplus.phonemanager.common.DialogCrossActivity"
        const val PHONE_MANAGER_PACKAGE = "com.coloros.phonemanager"
        const val RES_TYPE_STRING = "string"
        const val RES_TYPE_COLOR = "color"
        const val STRING_RESUME = "resume"
        const val COLOR_CONFIRM_ADD_TO_ALLOWLIST =
            "selector_confirm_add_to_allowlist"
        const val MAX_CONTEXT_WRAPPER_DEPTH = 8
        val STRING_RESOURCE_CLASSES =
            listOf(
                "com.oplus.phonemanager.common.R\$string",
                "com.coloros.phonemanager.R\$string",
            )
        val COLOR_RESOURCE_CLASSES =
            listOf(
                "com.oplus.phonemanager.common.R\$color",
                "com.coloros.phonemanager.R\$color",
            )
    }
}
