package com.lookie.oenhance

import android.content.Context
import android.content.Intent
import com.lookie.oenhance.contract.MODULE_PACKAGE
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.ScopeRestartContract
import com.lookie.oenhance.contract.SYSTEM_FRAMEWORK_SCOPE
import com.lookie.oenhance.domain.ModuleScopeSource

class ScopeRestartController(
    context: Context,
    private val moduleScopeSource: ModuleScopeSource,
) {
    private val applicationContext = context.applicationContext

    fun restart(packageNames: Collection<String>): Boolean {
        val scopeSnapshot =
            runCatching(moduleScopeSource::read)
                .onFailure { error ->
                    OEnhanceLog.w("重启作用域应用前读取 LSPosed 作用域失败", error)
                }
                .getOrNull()
        if (scopeSnapshot == null || !scopeSnapshot.available) {
            OEnhanceLog.w("无法读取当前 LSPosed 作用域，拒绝发送重启作用域应用指令")
            return false
        }
        val normalized =
            ScopeRestartContract.normalizeScopedRestartPackages(
                packageNames,
                scopeSnapshot.selectedPackages,
            )
        val packages =
            if (SYSTEM_FRAMEWORK_SCOPE in normalized) {
                listOf(SYSTEM_FRAMEWORK_SCOPE)
            } else {
                normalized
            }
        if (packages.isEmpty()) {
            OEnhanceLog.w("没有当前仍在 LSPosed 勾选且可重启的作用域应用")
            return false
        }
        return runCatching {
                applicationContext.sendBroadcast(
                    Intent(ScopeRestartContract.ACTION_RESTART_SCOPE_APPS)
                        .setPackage(MODULE_PACKAGE)
                        .putStringArrayListExtra(
                            ScopeRestartContract.EXTRA_SCOPE_PACKAGES,
                            ArrayList(packages),
                        )
                        .addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
                )
            }
            .onSuccess {
                OEnhanceLog.i("已发送重启作用域应用指令：${packages.joinToString()}")
            }
            .onFailure { OEnhanceLog.w("发送重启作用域应用指令失败", it) }
            .isSuccess
    }
}
