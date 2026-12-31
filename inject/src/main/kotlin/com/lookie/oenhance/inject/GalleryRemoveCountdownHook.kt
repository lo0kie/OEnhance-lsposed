package com.lookie.oenhance.inject

import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.RemoveCountdownTarget
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean

internal class GalleryRemoveCountdownHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec =
        FeatureSpec(EnhancementFeature.REMOVE_COUNTDOWN)
    private val failureLogged = AtomicBoolean(false)

    override fun onHookHost() {
        val helperClass =
            runCatching { hostLoader.loadClass(GALLERY_BOTTOM_MENU_HELPER) }
                .onFailure {
                    OEnhanceLog.w("未找到相册删除确认弹窗类，保留原生倒计时", it)
                }
                .getOrNull()
                ?: return
        val confirmDialog = findConfirmDialogMethod(helperClass)
        if (confirmDialog == null) {
            OEnhanceLog.w("未找到相册彻底删除确认弹窗方法，保留原生倒计时")
            return
        }
        hookMethod(confirmDialog).intercept { param ->
            if (
                param.args.getOrNull(COUNTDOWN_ARG_INDEX) == true && isEnabled()
            ) {
                param.args[COUNTDOWN_ARG_INDEX] = false
                OEnhanceLog.i("已移除相册「最近删除 - 彻底删除」确认倒计时")
            }
            param.callOriginal()
        }
        OEnhanceLog.i("相册彻底删除确认倒计时 Hook 安装完成")
    }

    private fun findConfirmDialogMethod(type: Class<*>): Method? {
        var current: Class<*>? = type
        while (current != null && current != Any::class.java) {
            val method =
                runCatching { current.declaredMethods.toList() }
                    .getOrDefault(emptyList())
                    .firstOrNull(::matchesConfirmDialog)
            if (method != null) {
                runCatching { method.isAccessible = true }.fold({}, {})
                OEnhanceLog.d {
                    "找到相册彻底删除确认方法：${type.simpleName}#${method.name}"
                }
                return method
            }
            current = current.superclass
        }
        return null
    }

    private fun matchesConfirmDialog(method: Method): Boolean {
        val parameterTypes = method.parameterTypes
        return method.returnType == Void.TYPE &&
            parameterTypes.size == 7 &&
            parameterTypes[0] == String::class.java &&
            parameterTypes[1] == CharSequence::class.java &&
            parameterTypes[2] == String::class.java &&
            parameterTypes[3] == Boolean::class.javaPrimitiveType &&
            parameterTypes[5] == Int::class.javaPrimitiveType
    }

    private fun isEnabled(): Boolean =
        try {
            session.isEffective(EnhancementFeature.REMOVE_COUNTDOWN) &&
                session
                    .snapshot()
                    .isRemoveCountdownTargetEnabled(
                        RemoveCountdownTarget.GALLERY_RECYCLE_DELETE,
                    )
        } catch (error: Throwable) {
            if (failureLogged.compareAndSet(false, true)) {
                OEnhanceLog.w("读取移除倒计时开关失败，保留原生倒计时", error)
            }
            false
        }

    override fun restoreNativeState() {
        OEnhanceLog.i("相册彻底删除确认已恢复原生倒计时")
    }

    private companion object {
        const val GALLERY_BOTTOM_MENU_HELPER =
            "com.oplus.gallery.business_lib.helper.BottomMenuHelper"
        const val COUNTDOWN_ARG_INDEX = 3
    }
}
