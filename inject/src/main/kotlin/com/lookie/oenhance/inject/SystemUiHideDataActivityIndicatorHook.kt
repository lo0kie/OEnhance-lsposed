package com.lookie.oenhance.inject

import android.content.res.Resources
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageView
import com.highcapable.yukihookapi.hook.param.HookParam
import com.lookie.oenhance.contract.DataActivityIndicatorTarget
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.OEnhanceLog
import java.lang.reflect.Method
import java.util.Collections
import java.util.WeakHashMap

private const val BIG_TYPE_PRIMARY_ARROW_ARG = 1
private const val BIG_TYPE_SECONDARY_ARROW_ARG = 3

internal class SystemUiHideDataActivityIndicatorHook : OEnhanceHooker() {
    override val featureSpec: FeatureSpec = FeatureSpec(alwaysActive = true)
    private val feature = EnhancementFeature.HIDE_DATA_ACTIVITY_INDICATOR

    @Volatile private var hideWifi = false
    @Volatile private var hideBluetooth = false
    @Volatile private var hideMobileData = false

    private val wifiViews =
        Collections.synchronizedMap(WeakHashMap<View, Boolean>())
    private val mobileViews =
        Collections.synchronizedMap(WeakHashMap<View, Boolean>())
    private val bluetoothPolicies =
        Collections.synchronizedMap(WeakHashMap<Any, Boolean>())

    private var composeState: Any? = null
    private var composeGetValue: Method? = null
    private var composeSetValue: Method? = null
    private var composeCounter = 0

    private val mainHandler by lazy(LazyThreadSafetyMode.NONE) {
        Handler(Looper.getMainLooper())
    }

    override fun onHookHost() {
        updateFlags(session.snapshot())
        setupComposeTrigger()
        installWifiHooks()
        installMobileViewHooks()
        installMobileComposeHooks()
        installBluetoothHook()
        OEnhanceLog.i(
            "状态栏数据活动指示器 Hook 安装完成：wifi=$hideWifi, " +
                "bluetooth=$hideBluetooth, mobile=$hideMobileData",
        )
    }

    override fun onSettingsChanged(
        previous: EnhancementSettings?,
        current: EnhancementSettings,
    ) {
        updateFlags(current)
        mainHandler.post {
            applyTrackedVisibility(wifiViews, hideWifi)
            applyTrackedVisibility(mobileViews, hideMobileData)
            refreshBluetoothPolicies()
            updateComposeTrigger(bump = true)
        }
        OEnhanceLog.i(
            "数据活动指示器设置更新：wifi=$hideWifi, " +
                "bluetooth=$hideBluetooth, mobile=$hideMobileData",
        )
    }

    override fun restoreNativeState() {
        hideWifi = false
        hideBluetooth = false
        hideMobileData = false
        mainHandler.post {
            applyTrackedVisibility(wifiViews, false)
            applyTrackedVisibility(mobileViews, false)
            refreshBluetoothPolicies()
            updateComposeTrigger(bump = true)
            synchronized(wifiViews) { wifiViews.clear() }
            synchronized(mobileViews) { mobileViews.clear() }
            synchronized(bluetoothPolicies) { bluetoothPolicies.clear() }
            OEnhanceLog.i("数据活动指示器已恢复系统原生显示")
        }
    }

    private fun updateFlags(settings: EnhancementSettings) {
        val enabled = settings.isFeatureEnabled(feature)
        hideWifi =
            enabled &&
                settings.isDataActivityIndicatorTargetEnabled(
                    DataActivityIndicatorTarget.WIFI,
                )
        hideBluetooth =
            enabled &&
                settings.isDataActivityIndicatorTargetEnabled(
                    DataActivityIndicatorTarget.BLUETOOTH,
                )
        hideMobileData =
            enabled &&
                settings.isDataActivityIndicatorTargetEnabled(
                    DataActivityIndicatorTarget.MOBILE_DATA,
                )
    }

    private fun installWifiHooks() {
        installHostHook(
            className = ColorOsTargets.SYSTEM_UI_WIFI_ACTIVITY_COLLECTOR,
            methodName = "emit",
            parameterCount = 2,
        ) { param ->
            val holder = param.instance
            val classId =
                (HostReflection.readField(holder, "\$r8\$classId") as? Number)
                    ?.toInt()
            val view =
                if (classId == 2) {
                    HostReflection.readField(holder, "this\$0") as? ImageView
                } else {
                    null
                }
            val resId =
                (param.args.getOrNull(0) as? Number)?.toInt() ?: 0
            val result = param.callOriginal()
            if (view != null && classId == 2) {
                trackAndApply(wifiViews, view, nativeVisible = resId > 0) {
                    hideWifi
                }
            }
            result
        }
        installHostHook(
            className = ColorOsTargets.SYSTEM_UI_AOSP_WIFI_ACTIVITY_COLLECTOR,
            methodName = "emit",
            parameterCount = 2,
        ) { param ->
            val view =
                HostReflection.readField(param.instance, "\$activityInView")
                    as? ImageView
            val visible = param.args.getOrNull(0) as? Boolean
            val result = param.callOriginal()
            if (view != null && visible != null) {
                trackAndApply(wifiViews, view, nativeVisible = visible) {
                    hideWifi
                }
            }
            result
        }
    }

    private fun installMobileViewHooks() {
        installHostHook(
            className = ColorOsTargets.SYSTEM_UI_OPLUS_MOBILE_BINDING,
            methodName = ColorOsTargets.SYSTEM_UI_OPLUS_MOBILE_UPDATE_DATA_ACTIVITY,
            parameterCount = 1,
        ) { param ->
            val view =
                HostReflection.readField(param.instance, "dataActivity")
                    as? ImageView
            val resId =
                (param.args.getOrNull(0) as? Number)?.toInt() ?: 0
            val result = param.callOriginal()
            if (view != null) {
                trackAndApply(mobileViews, view, nativeVisible = resId > 0) {
                    hideMobileData
                }
            }
            result
        }
        installHostHook(
            className = ColorOsTargets.SYSTEM_UI_OPLUS_MOBILE_BIG_TYPE_BINDER,
            methodName =
                ColorOsTargets.SYSTEM_UI_OPLUS_MOBILE_BIG_TYPE_UPDATE_ICON,
            parameterCount = 6,
        ) { param ->
            val result = param.callOriginal()
            val primaryArrow =
                param.args.getOrNull(BIG_TYPE_PRIMARY_ARROW_ARG) as? ImageView
            val secondaryArrow =
                param.args.getOrNull(BIG_TYPE_SECONDARY_ARROW_ARG) as? ImageView
            listOf(primaryArrow, secondaryArrow).forEach { view ->
                if (view != null) {
                    trackAndApply(
                        mobileViews,
                        view,
                        nativeVisible = view.visibility == View.VISIBLE,
                    ) { hideMobileData }
                }
            }
            result
        }
        installHostHook(
            className = ColorOsTargets.SYSTEM_UI_AOSP_MOBILE_ACTIVITY_COLLECTOR,
            methodName = "emit",
            parameterCount = 2,
        ) { param ->
            val view =
                HostReflection.readField(param.instance, "\$view") as? View
            val visible = param.args.getOrNull(0) as? Boolean
            val result = param.callOriginal()
            if (view != null && visible != null) {
                trackAndApply(mobileViews, view, nativeVisible = visible) {
                    hideMobileData
                }
            }
            result
        }
    }

    private fun installMobileComposeHooks() {
        installHostHook(
            className =
                ColorOsTargets.SYSTEM_UI_STACKED_MOBILE_ICON_VIEW_MODEL,
            methodName =
                ColorOsTargets.SYSTEM_UI_GET_ACTIVITY_INDICATOR_ICON,
            parameterCount = 0,
        ) { param ->
            updateComposeTrigger(bump = false)
            val result = param.callOriginal()
            if (hideMobileData) 0 else result
        }
        installHostHook(
            className =
                ColorOsTargets.SYSTEM_UI_STACKED_MOBILE_ICON_VIEW_MODEL,
            methodName =
                ColorOsTargets.SYSTEM_UI_GET_ACTIVITY_CONTAINER_VISIBLE,
            parameterCount = 0,
        ) { param ->
            updateComposeTrigger(bump = false)
            val result = param.callOriginal()
            if (hideMobileData) false else result
        }
    }

    private fun installBluetoothHook() {
        installHostHook(
            className = ColorOsTargets.SYSTEM_UI_PHONE_STATUS_BAR_POLICY,
            methodName = ColorOsTargets.SYSTEM_UI_GET_BLUETOOTH_ICON_RES,
            parameterCount = 0,
        ) { param ->
            val result = param.callOriginal()
            val policy = param.instance
            synchronized(bluetoothPolicies) { bluetoothPolicies[policy] = true }
            val resId = (result as? Number)?.toInt()
            val shouldReplace =
                if (hideBluetooth) {
                    val transferIcon =
                        bluetoothIconId(
                            policy,
                            ColorOsTargets.SYSTEM_UI_BLUETOOTH_TRANSFER_ICON,
                            ColorOsTargets.SYSTEM_UI_BLUETOOTH_TRANSFER_ICON_ID,
                        )
                    val connectedActivityIcon =
                        bluetoothIconId(
                            policy,
                            ColorOsTargets.SYSTEM_UI_BLUETOOTH_CONNECTED_ICON,
                            ColorOsTargets.SYSTEM_UI_BLUETOOTH_CONNECTED_ICON_ID,
                        )
                    resId == transferIcon || resId == connectedActivityIcon
                } else {
                    false
                }
            if (shouldReplace) {
                bluetoothIconWithoutActivity(policy)
            } else {
                result
            }
        }
    }

    private fun installHostHook(
        className: String,
        methodName: String,
        parameterCount: Int,
        onIntercepted: (HookParam) -> Any?,
    ) {
        val hostClass =
            runCatching { hostLoader.loadClass(className) }
                .onFailure { OEnhanceLog.w("未找到 SystemUI 类：$className", it) }
                .getOrNull()
                ?: return
        val method =
            HostReflection.findMethod(
                hostClass,
                methodName,
                parameterCount = parameterCount,
            )
        if (method == null) {
            OEnhanceLog.w("未找到 SystemUI 方法：$className#$methodName")
            return
        }
        runCatching {
                hookMethod(method).intercept { param -> onIntercepted(param) }
            }
            .onFailure { OEnhanceLog.e("安装 SystemUI Hook 失败：$className#$methodName", it) }
    }

    private fun trackAndApply(
        tracked: MutableMap<View, Boolean>,
        view: View,
        nativeVisible: Boolean,
        hidden: () -> Boolean,
    ) {
        synchronized(tracked) { tracked[view] = nativeVisible }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            applyViewTarget(view, nativeVisible, hidden())
        } else {
            mainHandler.post {
                applyViewTarget(view, nativeVisible, hidden())
            }
        }
    }

    private fun applyTrackedVisibility(
        tracked: MutableMap<View, Boolean>,
        hidden: Boolean,
    ) {
        val entries =
            synchronized(tracked) {
                tracked.entries.map { entry -> entry.key to entry.value }
            }
        entries.forEach { (view, nativeVisible) ->
            applyViewTarget(view, nativeVisible, hidden)
        }
    }

    private fun refreshBluetoothPolicies() {
        val policies =
            synchronized(bluetoothPolicies) {
                bluetoothPolicies.keys.toList()
            }
        policies.forEach { policy ->
            val updateMethod =
                HostReflection.findMethod(
                    policy.javaClass,
                    ColorOsTargets.SYSTEM_UI_UPDATE_BLUETOOTH,
                    parameterCount = 0,
                ) ?: return@forEach
            runCatching { HostReflection.invoke(policy, updateMethod) }
                .onFailure { error ->
                    OEnhanceLog.w("刷新蓝牙状态栏图标失败", error)
                }
        }
    }

    private fun setupComposeTrigger() {
        runCatching {
                val snapshotState =
                    hostLoader.loadClass(
                        "androidx.compose.runtime.SnapshotStateKt",
                    )
                val policyClass =
                    hostLoader.loadClass(
                        "androidx.compose.runtime.SnapshotMutationPolicy",
                    )
                val policy =
                    snapshotState
                        .getMethod("structuralEqualityPolicy")
                        .invoke(null)
                val state =
                    snapshotState
                        .getMethod(
                            "mutableStateOf",
                            Any::class.java,
                            policyClass,
                        )
                        .invoke(null, 0, policy)
                composeState = state
                composeGetValue =
                    state.javaClass
                        .getMethod("getValue")
                        .also { method -> method.isAccessible = true }
                composeSetValue =
                    state.javaClass
                        .getMethod("setValue", Any::class.java)
                        .also { method -> method.isAccessible = true }
            }
            .onFailure { OEnhanceLog.w("初始化 Compose 刷新触发器失败", it) }
    }

    private fun updateComposeTrigger(bump: Boolean) {
        val state = composeState ?: return
        if (bump) {
            val setter = composeSetValue
            if (setter != null) {
                runCatching {
                        composeCounter += 1
                        setter.invoke(state, composeCounter)
                    }
                    .onFailure {
                        OEnhanceLog.w("刷新数据活动指示器布局失败", it)
                    }
            }
        } else {
            val getter = composeGetValue
            if (getter != null) {
                runCatching { getter.invoke(state) }
                    .onFailure { error ->
                        OEnhanceLog.d {
                            "读取 Compose 刷新触发器失败：${error.message}"
                        }
                    }
            }
        }
    }
}

private fun applyViewTarget(
    view: View,
    nativeVisible: Boolean,
    hidden: Boolean,
) {
    val target =
        if (hidden || !nativeVisible) {
            View.GONE
        } else {
            View.VISIBLE
        }
    if (view.visibility != target) {
        view.visibility = target
    }
}

private fun bluetoothIconWithoutActivity(policy: Any): Int {
    val connected =
        (HostReflection.readField(policy, "bluetoothConnected") as? Boolean)
            ?: false
    val iconId =
        if (connected) {
            val batteryLevel =
                (HostReflection.readField(policy, "bluetoothBatteryLevel")
                        as? Number)
                    ?.toInt() ?: -1
            val batteryIcons =
                runCatching {
                        HostReflection.findField(
                                policy.javaClass,
                                "BT_BATTERY_BLACK",
                            )
                            ?.get(null) as? IntArray
                    }
                    .getOrNull()
            if (
                batteryIcons != null &&
                    batteryLevel >= 0 &&
                    batteryLevel < batteryIcons.size
            ) {
                batteryIcons[batteryLevel]
            } else {
                bluetoothPlainIcon(policy)
            }
        } else {
            bluetoothPlainIcon(policy)
        }
    return iconId
}

private fun bluetoothPlainIcon(policy: Any): Int =
    bluetoothIconId(
        policy,
        ColorOsTargets.SYSTEM_UI_BLUETOOTH_DISCONNECTED_ICON,
        ColorOsTargets.SYSTEM_UI_BLUETOOTH_DISCONNECTED_ICON_ID,
    )

private fun bluetoothIconId(
    policy: Any,
    drawableName: String,
    fallbackId: Int,
): Int {
    val resources =
        HostReflection.readField(policy, "resources") as? Resources
    val resolved =
        runCatching {
                resources
                    ?.getIdentifier(
                        drawableName,
                        "drawable",
                        "com.android.systemui",
                    )
                    ?.takeIf { it != 0 }
            }
            .getOrNull()
    return resolved ?: fallbackId
}
