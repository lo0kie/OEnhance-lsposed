package com.lookie.oenhance.inject

import android.os.SystemClock
import com.lookie.oenhance.contract.OEnhanceLog

internal object HookFailureReporter {
    private const val DUPLICATE_WINDOW_MILLIS = 5_000L

    private val lock = Any()
    private val lastReportedAt = mutableMapOf<String, Long>()
    private val suppressed = mutableMapOf<String, Int>()
    private val callbackFailure = ThreadLocal<Throwable?>()

    fun onCallbackFailure(
        context: String,
        error: Throwable,
    ) {
        callbackFailure.set(error)
        report(context, "回调失败", error)
    }

    fun onInvocationFailure(
        context: String,
        error: Throwable,
    ) {
        if (callbackFailure.get() === error) {
            callbackFailure.remove()
            return
        }
        report(context, "调用失败", error)
    }

    private fun report(
        context: String,
        stage: String,
        error: Throwable,
    ) {
        val now = SystemClock.elapsedRealtime()
        val suppressedCount = synchronized(lock) {
            val last = lastReportedAt[context]
            if (last != null && now - last < DUPLICATE_WINDOW_MILLIS) {
                suppressed[context] = (suppressed[context] ?: 0) + 1
                return
            }
            lastReportedAt[context] = now
            suppressed.remove(context) ?: 0
        }
        val suffix =
            if (suppressedCount > 0) {
                "（此前抑制 $suppressedCount 次）"
            } else {
                ""
            }
        OEnhanceLog.e("Hook $stage：$context$suffix", error)
    }
}
