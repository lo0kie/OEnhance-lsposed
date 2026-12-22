package com.lookie.oenhance

import android.content.Context
import android.content.Intent
import com.lookie.oenhance.contract.MODULE_PACKAGE
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.ScopeRestartContract

class ScopeRestartController(context: Context) {
    private val applicationContext = context.applicationContext

    fun restart(): Boolean =
        runCatching {
                applicationContext.sendBroadcast(
                    Intent(ScopeRestartContract.ACTION_RESTART_SCOPE_APPS)
                        .setPackage(MODULE_PACKAGE)
                        .addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
                )
            }
            .onSuccess { OEnhanceLog.i("已发送重启作用域应用指令") }
            .onFailure { OEnhanceLog.w("发送重启作用域应用指令失败", it) }
            .isSuccess
}
