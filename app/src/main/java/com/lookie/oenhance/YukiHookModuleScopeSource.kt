package com.lookie.oenhance

import com.highcapable.yukihookapi.YukiHook
import com.lookie.oenhance.contract.LsposedScope
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.domain.ModuleScopeSnapshot
import com.lookie.oenhance.domain.ModuleScopeSource

class YukiHookModuleScopeSource : ModuleScopeSource {
    override fun read(): ModuleScopeSnapshot {
        val moduleScope =
            runCatching { YukiHook.Module.scope }
                .getOrElse { error ->
                    OEnhanceLog.w("YukiHook 模块作用域接口不可用", error)
                    return ModuleScopeSnapshot.unavailable
                }
        if (!moduleScope.isAvailable) {
            OEnhanceLog.w("YukiHook 模块作用域服务尚未连接")
            return ModuleScopeSnapshot.unavailable
        }
        val packages =
            runCatching { moduleScope.packages }
                .getOrElse { error ->
                    OEnhanceLog.w("读取 YukiHook 模块作用域失败", error)
                    return ModuleScopeSnapshot.unavailable
                }
        val selectedScopes =
            LsposedScope.entries
                .filter { scope ->
                    scope.identifier in packages
                }.toSet()
        OEnhanceLog.d { "YukiHook 当前作用域：${packages.joinToString()}" }
        return ModuleScopeSnapshot(
            available = true,
            selectedScopes = selectedScopes,
            selectedPackages = packages.toSet(),
        )
    }
}
