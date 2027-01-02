package com.lookie.oenhance.inject

import android.os.Handler
import android.os.Looper
import android.view.ViewParent
import android.widget.TextView
import com.highcapable.yukihookapi.hook.param.HookParam
import com.lookie.oenhance.contract.DEFAULT_NOTIFICATION_CENTER_DATE_FORMAT
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.formatNotificationCenterDate
import java.lang.reflect.Method
import java.util.Collections
import java.util.WeakHashMap

private const val MAX_PARENT_DEPTH = 12

internal class SystemUiNotificationCenterDateFormatHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(alwaysActive = true)
    private val feature = EnhancementFeature.NOTIFICATION_CENTER_DATE_FORMAT

    @Volatile private var dateFormatEnabled = false
    @Volatile
    private var dateFormatPattern = DEFAULT_NOTIFICATION_CENTER_DATE_FORMAT

    private val trackedViews =
        Collections.synchronizedMap(WeakHashMap<TextView, Boolean>())
    private var updateClockMethod: Method? = null

    private val mainHandler by lazy(LazyThreadSafetyMode.NONE) {
        Handler(Looper.getMainLooper())
    }

    override fun onHookHost() {
        applySettings(session.snapshot())
        val hostClass =
            runCatching {
                    hostLoader.loadClass(ColorOsTargets.SYSTEM_UI_QS_DATE_VIEW)
                }
                .onFailure { OEnhanceLog.w("未找到 SystemUI 日期视图类", it) }
                .getOrNull()
                ?: return
        val method =
            HostReflection.findMethod(
                hostClass,
                ColorOsTargets.SYSTEM_UI_QS_DATE_VIEW_UPDATE_CLOCK,
                parameterCount = 0,
            )
        if (method == null) {
            OEnhanceLog.w("未找到 SystemUI 日期刷新方法：OplusQSDateView#updateClock")
            return
        }
        updateClockMethod = method
        runCatching {
                hookMethod(method).intercept { param -> interceptUpdateClock(param) }
            }
            .onFailure { OEnhanceLog.e("安装通知中心日期格式 Hook 失败", it) }
        OEnhanceLog.i("通知中心日期格式 Hook 安装完成")
    }

    override fun onSettingsChanged(
        previous: EnhancementSettings?,
        current: EnhancementSettings,
    ) {
        applySettings(current)
        refreshTrackedViews()
        OEnhanceLog.i(
            "通知中心日期格式设置更新：enabled=$dateFormatEnabled, " +
                "pattern=$dateFormatPattern",
        )
    }

    override fun restoreNativeState() {
        dateFormatEnabled = false
        dateFormatPattern = DEFAULT_NOTIFICATION_CENTER_DATE_FORMAT
        refreshTrackedViews(clearAfterRefresh = true)
    }

    private fun applySettings(settings: EnhancementSettings) {
        dateFormatEnabled = settings.isFeatureEnabled(feature)
        dateFormatPattern = settings.notificationCenterDateFormat
    }

    private fun interceptUpdateClock(param: HookParam): Any? {
        val view = param.instanceOrNull<TextView>()
        val formatted =
            if (view != null && isNotificationCenterDateView(view)) {
                synchronized(trackedViews) { trackedViews[view] = true }
                formattedDateText()
            } else {
                null
            }
        if (view == null || formatted == null) return param.callOriginal()
        applyFormattedTextAsync(view, formatted)
        return null
    }

    private fun formattedDateText(): String? =
        if (dateFormatEnabled) {
            formatNotificationCenterDate(dateFormatPattern)
        } else {
            null
        }

    private fun applyFormattedTextAsync(view: TextView, formatted: String) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            applyFormattedText(view, formatted)
        } else {
            mainHandler.post { applyFormattedText(view, formatted) }
        }
    }

    private fun applyFormattedText(view: TextView, formatted: String) {
        if (view.text.toString() != formatted) {
            view.text = formatted
        }
    }

    private fun refreshTrackedViews(clearAfterRefresh: Boolean = false) {
        mainHandler.post {
            val method = updateClockMethod
            val views = synchronized(trackedViews) { trackedViews.keys.toList() }
            if (method != null) {
                views.forEach { view ->
                    runCatching { method.invoke(view) }
                        .onFailure { error ->
                            OEnhanceLog.w("刷新通知中心日期显示失败", error)
                        }
                }
            }
            if (clearAfterRefresh) {
                synchronized(trackedViews) { trackedViews.clear() }
            }
        }
    }

    private fun isNotificationCenterDateView(view: TextView): Boolean {
        var parent: ViewParent? = view.parent
        var depth = 0
        while (parent != null && depth < MAX_PARENT_DEPTH) {
            if (parent.javaClass.name == ColorOsTargets.SYSTEM_UI_SIMPLE_QS_HEADER) {
                return true
            }
            parent = parent.parent
            depth += 1
        }
        return false
    }
}
