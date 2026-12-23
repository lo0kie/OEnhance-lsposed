package com.lookie.oenhance.inject

import android.content.Context
import android.provider.Settings
import com.lookie.oenhance.contract.OEnhanceLog

internal fun restoreClockSecondsNativeState(context: Context?): Boolean {
    if (context == null) {
        OEnhanceLog.w("恢复状态栏时间原生显示失败：无法获取宿主上下文")
        return false
    }
    return runCatching {
            val resolver = context.contentResolver
            val mode =
                Settings.Secure.getInt(
                    resolver,
                    ColorOsTargets.CLOCK_SECONDS_MODE,
                    ColorOsTargets.CLOCK_MODE_OFF,
                )
            if (mode != ColorOsTargets.CLOCK_MODE_PERSISTENT) {
                OEnhanceLog.d { "状态栏时间已是原生模式，无需恢复" }
                false
            } else {
                Settings.Secure.putInt(
                    resolver,
                    ColorOsTargets.CLOCK_SECONDS_MODE,
                    ColorOsTargets.CLOCK_MODE_OFF,
                )
                Settings.Secure.putLong(
                    resolver,
                    ColorOsTargets.CLOCK_SECONDS_DEADLINE,
                    0L,
                )
                Settings.Secure.putInt(
                    resolver,
                    ColorOsTargets.CLOCK_SECONDS_LEGACY,
                    0,
                )
                OEnhanceLog.i("状态栏时间已恢复系统原生显示")
                true
            }
        }
        .onFailure { error ->
            OEnhanceLog.w("恢复状态栏时间原生显示失败", error)
        }
        .getOrDefault(false)
}
