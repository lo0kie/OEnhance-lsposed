package com.lookie.oenhance

import android.util.Log
import com.lookie.oenhance.contract.OEnhanceLog

object AndroidLogBridge {
    fun install() {
        OEnhanceLog.bindModuleSink { priority, tag, message, error ->
            when {
                error != null -> Log.println(priority, tag, "$message\n${Log.getStackTraceString(error)}")
                else -> Log.println(priority, tag, message)
            }
        }
    }
}
