package com.lookie.oenhance

import com.highcapable.yukihookapi.YukiHook
import com.lookie.oenhance.contract.LsposedScope
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.domain.ModuleScopeManager

class YukiHookModuleScopeManager : ModuleScopeManager {
    override fun requestScopes(
        scopes: Collection<LsposedScope>,
        onResult: (Boolean) -> Unit,
    ): Boolean {
        if (scopes.isEmpty()) return false
        val moduleScope =
            runCatching { YukiHook.Module.scope }
                .getOrElse { error ->
                    OEnhanceLog.w("YukiHook 模块作用域接口不可用", error)
                    return false
                }
        if (!moduleScope.isAvailable) {
            OEnhanceLog.w("YukiHook 模块作用域服务尚未连接")
            return false
        }
        moduleScope.request(
            scopes.map { scope -> scope.identifier },
        ) { isSuccess, message, _ ->
            if (isSuccess) {
                OEnhanceLog.i("请求勾选 LSPosed 作用域成功")
            } else {
                OEnhanceLog.w("请求勾选 LSPosed 作用域失败：$message")
            }
            onResult(isSuccess)
        }
        return true
    }
}
