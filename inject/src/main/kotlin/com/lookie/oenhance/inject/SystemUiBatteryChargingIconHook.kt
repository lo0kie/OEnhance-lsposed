package com.lookie.oenhance.inject

import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageView
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.OEnhanceLog
import java.util.Collections
import java.util.WeakHashMap

internal class SystemUiBatteryChargingIconHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec =
        FeatureSpec(alwaysActive = true)
    private val feature = EnhancementFeature.HIDE_BATTERY_CHARGING_ICON

    private val trackedVisibility =
        Collections.synchronizedMap(WeakHashMap<ImageView, Boolean>())
    private val mainHandler by lazy(LazyThreadSafetyMode.NONE) {
        Handler(Looper.getMainLooper())
    }

    override fun onHookHost() {
        val binderClass =
            runCatching {
                    hostLoader.loadClass(ColorOsTargets.SYSTEM_UI_BATTERY_VIEW_BINDER)
                }
                .onFailure { OEnhanceLog.e("未找到 SystemUI 电池图标绑定类", it) }
                .getOrNull()
                ?: return
        val updateChargingView =
            HostReflection.findMethod(
                binderClass,
                ColorOsTargets.SYSTEM_UI_UPDATE_CHARGING_VIEW,
                parameterCount = 3,
            ) { method -> method.parameterTypes[0] == ImageView::class.java }
        if (updateChargingView == null) {
            OEnhanceLog.w("未找到 SystemUI 电池充电图标更新入口")
            return
        }
        hookMethod(updateChargingView).intercept { param ->
            val view = param.args.getOrNull(0) as? ImageView
            val chargeIcon = param.args.getOrNull(2)
            val result = param.callOriginal()
            if (view != null && chargeIcon != null) {
                val visible =
                    HostReflection.readField(chargeIcon, "isVisible") as? Boolean ?: false
                trackedVisibility[view] = visible
                if (visible) {
                    view.visibility =
                        if (session.snapshot().isFeatureEnabled(feature)) View.GONE else View.VISIBLE
                }
            }
            result
        }
        OEnhanceLog.i("状态栏电池充电图标 Hook 安装完成")
    }

    override fun onSettingsChanged(
        previous: EnhancementSettings?,
        current: EnhancementSettings,
    ) {
        if (current.isFeatureEnabled(feature)) {
            mainHandler.post(::hideTrackedViews)
        } else {
            mainHandler.post(::showTrackedViews)
        }
    }

    override fun restoreNativeState() {
        mainHandler.post {
            showTrackedViews()
            synchronized(trackedVisibility) { trackedVisibility.clear() }
            OEnhanceLog.i("状态栏电池充电图标已恢复系统原生显示")
        }
    }

    private fun hideTrackedViews() {
        var changed = 0
        synchronized(trackedVisibility) {
            trackedVisibility.forEach { (view, visible) ->
                if (visible && view.visibility != View.GONE) {
                    view.visibility = View.GONE
                    changed++
                }
            }
        }
        if (changed > 0) {
            OEnhanceLog.i("状态栏电池充电图标已隐藏：count=$changed")
        }
    }

    private fun showTrackedViews() {
        var changed = 0
        synchronized(trackedVisibility) {
            trackedVisibility.forEach { (view, visible) ->
                if (visible && view.visibility != View.VISIBLE) {
                    view.visibility = View.VISIBLE
                    changed++
                }
            }
        }
        if (changed > 0) {
            OEnhanceLog.i("状态栏电池充电图标已恢复显示：count=$changed")
        }
    }
}
