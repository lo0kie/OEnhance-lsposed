package com.lookie.oenhance.inject

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import com.lookie.oenhance.contract.OEnhanceLog

internal object VpnWarningSelfTest {
    const val ACTION_TRIGGER = "com.lookie.oenhance.DEBUG_VPN_WARNING"

    private const val FIRST_DELAY_MS = 2000L
    private const val RETRY_DELAY_MS = 2000L
    private const val MAX_ATTEMPTS = 15
    @Volatile private var registeredContext: Context? = null
    @Volatile private var registeredReceiver: BroadcastReceiver? = null

    fun schedule(
        applicationProvider: () -> Context?,
        registerCleanup: (() -> Unit) -> Unit,
    ) {
        val handler = Handler(Looper.getMainLooper())
        registerCleanup {
            handler.removeCallbacksAndMessages(null)
            unregister()
        }
        var attempts = 0
        lateinit var attempt: Runnable
        attempt =
            Runnable {
                val context = applicationProvider()
                if (context == null) {
                    attempts += 1
                    if (attempts < MAX_ATTEMPTS) {
                        handler.postDelayed(attempt, RETRY_DELAY_MS)
                    } else {
                        OEnhanceLog.w("VPN 弹窗自测接收器注册失败：拿不到 Application")
                    }
                    return@Runnable
                }
                register(context)
            }
        handler.postDelayed(attempt, FIRST_DELAY_MS)
    }

    private fun register(context: Context) {
        if (registeredReceiver != null) return
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    if (intent.action == ACTION_TRIGGER) {
                        trigger(context)
                    }
                }
            }
        runCatching {
                context.registerReceiver(
                    receiver,
                    IntentFilter(ACTION_TRIGGER),
                    Context.RECEIVER_EXPORTED,
                )
            }
            .onSuccess {
                registeredContext = context
                registeredReceiver = receiver
                OEnhanceLog.i("VPN 弹窗自测接收器已注册：$ACTION_TRIGGER")
            }
            .onFailure { OEnhanceLog.w("VPN 弹窗自测接收器注册失败", it) }
    }

    private fun unregister() {
        val context = registeredContext
        val receiver = registeredReceiver
        registeredContext = null
        registeredReceiver = null
        if (context != null && receiver != null) {
            runCatching { context.unregisterReceiver(receiver) }
                .onFailure { OEnhanceLog.w("VPN 弹窗自测接收器注销失败", it) }
        }
    }

    private fun trigger(context: Context) {
        val serviceClass =
            runCatching { context.classLoader.loadClass(ColorOsTargets.VPN_MONITOR_SERVICE) }
                .getOrNull()
        if (serviceClass != null) {
            val invoked =
                runCatching {
                        val getInstance =
                            HostReflection.findMethod(
                                serviceClass,
                                "getInstance",
                                parameterCount = 0,
                            ) ?: error("getInstance 不存在")
                        val instance =
                            getInstance.invoke(null) ?: error("getInstance 返回 null")
                        if (HostReflection.readField(instance, "mHandler") == null) {
                            error("VpnMonitorService 尚未初始化")
                        }
                        val showDialog =
                            HostReflection.findMethod(
                                serviceClass,
                                ColorOsTargets.VPN_MONITOR_SHOW_DIALOG,
                                parameterCount = 1,
                            ) { method -> method.parameterTypes[0] == String::class.java }
                                ?: error("showNoInternetDialog 不存在")
                        HostReflection.invoke(instance, showDialog, "com.android.settings")
                        true
                    }
                    .onFailure {
                        OEnhanceLog.w(
                            "VPN 弹窗自测：调用 VpnMonitorService 失败，改为直接启动弹窗 Activity",
                            it,
                        )
                    }
                    .getOrDefault(false)
            if (invoked) {
                OEnhanceLog.i("VPN 弹窗自测：已调用 VpnMonitorService.showNoInternetDialog")
                return
            }
        }
        val intent =
            Intent()
                .setClassName(
                    ColorOsTargets.VPN_MONITOR_DIALOG_PACKAGE,
                    ColorOsTargets.VPN_MONITOR_DIALOG_ACTIVITY,
                )
                .putExtra("app_name", "OEnhance 自测")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
            .onSuccess {
                OEnhanceLog.i("VPN 弹窗自测：已请求启动 VpnMonitorDialogActivity")
            }
            .onFailure { OEnhanceLog.e("VPN 弹窗自测：启动 VpnMonitorDialogActivity 失败", it) }
    }
}
