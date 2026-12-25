package com.lookie.oenhance.inject

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.SETTINGS_UPDATED_ACTION
import java.util.concurrent.atomic.AtomicBoolean

internal object SettingsRefreshBridge {
    private val registered = AtomicBoolean(false)

    fun register(
        context: Context?,
        onSettingsUpdated: () -> Unit,
    ) {
        if (context == null) return
        if (!registered.compareAndSet(false, true)) return
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    context: Context?,
                    intent: Intent?,
                ) {
                    if (intent?.action == SETTINGS_UPDATED_ACTION) {
                        onSettingsUpdated()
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
            .onFailure { error ->
                registered.set(false)
                OEnhanceLog.w("设置更新广播注册失败", error)
            }
    }
}
