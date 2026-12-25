package com.lookie.oenhance.inject

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.SETTINGS_UPDATED_ACTION
import java.util.concurrent.atomic.AtomicBoolean

internal object SettingsRefreshBridge {
    private val lock = Any()
    private var registeredContext: Context? = null
    private var registeredReceiver: BroadcastReceiver? = null

    fun register(
        context: Context?,
        onSettingsUpdated: () -> Unit,
    ) {
        if (context == null) return
        synchronized(lock) {
            if (registeredContext === context && registeredReceiver != null) return
            val oldContext = registeredContext
            val oldReceiver = registeredReceiver
            if (oldContext != null && oldReceiver != null) {
                runCatching { oldContext.unregisterReceiver(oldReceiver) }
                    .onFailure { OEnhanceLog.w("设置更新广播反注册失败", it) }
            }
            val receiver =
                object : BroadcastReceiver() {
                    override fun onReceive(
                        context: Context?,
                        intent: Intent?,
                    ) {
                        if (intent?.action == SETTINGS_UPDATED_ACTION) {
                            runCatching { onSettingsUpdated() }
                                .onFailure { OEnhanceLog.w("设置刷新回调失败", it) }
                        }
                    }
                }
            runCatching {
                    context.registerReceiver(
                        receiver,
                        IntentFilter(SETTINGS_UPDATED_ACTION),
                        Context.RECEIVER_EXPORTED,
                    )
                }
                .onSuccess {
                    registeredContext = context
                    registeredReceiver = receiver
                }
                .onFailure { error ->
                    registeredContext = null
                    registeredReceiver = null
                    OEnhanceLog.w("设置更新广播注册失败", error)
                }
        }
    }

    fun unregister() {
        synchronized(lock) {
            val context = registeredContext
            val receiver = registeredReceiver
            registeredContext = null
            registeredReceiver = null
            if (context != null && receiver != null) {
                runCatching { context.unregisterReceiver(receiver) }
                    .onFailure { OEnhanceLog.w("设置更新广播反注册失败", it) }
            }
        }
    }
}
