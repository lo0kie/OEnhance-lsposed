package com.lookie.oenhance.inject.feature.installer

import android.app.Activity
import android.view.View
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.inject.ColorOsTargets
import com.lookie.oenhance.inject.HostReflection
import com.lookie.oenhance.inject.OEnhanceHooker
import com.lookie.oenhance.inject.FeatureSpec

internal class InstallerScanHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(com.lookie.oenhance.contract.EnhancementFeature.SKIP_INSTALLER_SCAN)
    private val feature = com.lookie.oenhance.contract.EnhancementFeature.SKIP_INSTALLER_SCAN

    override fun onHookHost() {
        val activityClass =
            runCatching {
                    hostLoader.loadClass(ColorOsTargets.PACKAGE_INSTALLER_ACTIVITY)
                }
                .onFailure { OEnhanceLog.e("未找到 ColorOS 安装器 Activity", it) }
                .getOrNull()
                ?: return
        val scanEntry =
            HostReflection.findMethod(
                activityClass,
                ColorOsTargets.INSTALLER_SCAN_ENTRY,
                parameterCount = 0,
            )
        if (scanEntry == null) {
            OEnhanceLog.w("未找到安装器扫描入口")
            return
        }
        hookMethod(scanEntry).intercept { param ->
            if (!session.isEffective(feature)) return@intercept param.callOriginal()
            val activity =
                param.instanceOrNull<Activity>() ?: run {
                    OEnhanceLog.w("扫描入口宿主不是 Activity，保留原生流程")
                    return@intercept param.callOriginal()
                }
            if (activity.isFinishing || activity.isDestroyed) {
                return@intercept param.callOriginal()
            }
            val scanPanel = findScanPanel(activity)
            val showConfirm =
                HostReflection.findMethod(
                    activity.javaClass,
                    ColorOsTargets.INSTALLER_SHOW_CONFIRM,
                    parameterCount = 0,
                )
            if (scanPanel == null || showConfirm == null) {
                OEnhanceLog.w("安装器扫描面板或确认入口缺失，保留原生流程")
                return@intercept param.callOriginal()
            }
            val previousVisibility = scanPanel.visibility
            val skipped =
                runCatching {
                        scanPanel.visibility = View.GONE
                        HostReflection.invoke(activity, showConfirm)
                        true
                    }
                    .onFailure {
                        OEnhanceLog.e("跳过安装器扫描失败，恢复原生流程", it)
                        runCatching { scanPanel.visibility = previousVisibility }.fold({}, {})
                    }
                    .getOrDefault(false)
            if (skipped) {
                runCatching { scanPanel.visibility = previousVisibility }
                    .onFailure { OEnhanceLog.w("恢复安装器扫描面板可见性失败", it) }
                OEnhanceLog.i("已跳过安装器扫描")
                null
            } else {
                param.callOriginal()
            }
        }
        OEnhanceLog.i("安装器扫描 Hook 安装完成")
    }

    private fun findScanPanel(activity: Activity): View? {
        val resourceId =
            runCatching {
                    activity.resources.getIdentifier(
                        ColorOsTargets.INSTALLER_SCAN_PANEL_ID,
                        "id",
                        activity.packageName,
                    )
                }
                .getOrDefault(0)
        if (resourceId != 0) {
            activity.findViewById<View>(resourceId)?.let { panel ->
                OEnhanceLog.d { "安装器扫描面板通过资源 ID 找到：resId=$resourceId" }
                return panel
            }
        }
        val panel =
            HostReflection.readField(
            activity,
            ColorOsTargets.INSTALLER_SCAN_PANEL_FIELD,
        ) as? View
        if (panel != null) {
            OEnhanceLog.d { "安装器扫描面板通过字段找到：${panel.javaClass.simpleName}" }
        }
        return panel
    }

    override fun restoreNativeState() {
        OEnhanceLog.i("安装器扫描已恢复系统原生限制")
    }
}
