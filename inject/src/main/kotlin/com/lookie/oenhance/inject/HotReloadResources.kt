package com.lookie.oenhance.inject

import com.lookie.oenhance.contract.OEnhanceLog
import java.util.concurrent.CopyOnWriteArrayList

internal object HotReloadResources {
    private val disposers = CopyOnWriteArrayList<() -> Unit>()

    fun register(disposer: () -> Unit) {
        disposers += disposer
    }

    fun disposeAll() {
        val pending = disposers.toList().asReversed()
        disposers.clear()
        pending.forEach { disposer ->
            runCatching { disposer() }
                .onFailure { OEnhanceLog.w("热重载清理模块资源失败", it) }
        }
    }
}
