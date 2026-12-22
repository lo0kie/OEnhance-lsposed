package com.lookie.oenhance

import android.os.Handler
import android.os.Looper
import com.highcapable.yukihookapi.YukiHook
import com.highcapable.yukihookapi.hook.xposed.reload.entity.ModuleReloadStatus
import com.lookie.oenhance.contract.OEnhanceLog
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

internal enum class HotReloadStartResult {
    STARTED,
    ALREADY_RUNNING,
    UNAVAILABLE,
    NO_TARGETS,
}

internal data class HotReloadSummary(
    val total: Int,
    val succeeded: Int,
)

internal class HotReloadController {
    private val running = AtomicBoolean(false)
    private val mainHandler = Handler(Looper.getMainLooper())

    fun reload(onFinished: (HotReloadSummary) -> Unit): HotReloadStartResult {
        if (!running.compareAndSet(false, true)) return HotReloadStartResult.ALREADY_RUNNING

        val reload =
            runCatching { YukiHook.Module.reload }
                .onFailure { OEnhanceLog.w("读取 YukiHook 热重载接口失败", it) }
                .getOrNull()
        if (reload == null || !runCatching { reload.isAvailable }.getOrDefault(false)) {
            running.set(false)
            return HotReloadStartResult.UNAVAILABLE
        }

        val targets =
            runCatching { reload.targets }
                .onFailure { OEnhanceLog.w("查询热重载宿主失败", it) }
                .getOrNull()
        if (targets.isNullOrEmpty()) {
            running.set(false)
            return HotReloadStartResult.NO_TARGETS
        }

        val remaining = AtomicInteger(targets.size)
        val succeeded = AtomicInteger(0)
        val batchDone = AtomicBoolean(false)
        val timeout =
            Runnable {
                if (batchDone.compareAndSet(false, true)) {
                    running.set(false)
                    OEnhanceLog.w("热重载请求超时：仍未收到所有宿主结果")
                    val summary = HotReloadSummary(targets.size, succeeded.get())
                    mainHandler.post { onFinished(summary) }
                }
            }

        fun completeBatch() {
            if (!batchDone.compareAndSet(false, true)) return
            running.set(false)
            mainHandler.removeCallbacks(timeout)
            val summary = HotReloadSummary(targets.size, succeeded.get())
            mainHandler.post { onFinished(summary) }
        }

        mainHandler.postDelayed(timeout, REQUEST_TIMEOUT_MS)
        targets.forEach { target ->
            val settled = AtomicBoolean(false)

            fun settle(
                status: ModuleReloadStatus?,
                message: String?,
                error: Throwable?,
            ) {
                if (!settled.compareAndSet(false, true)) return
                val targetInfo =
                    "${target.processName}(pid=${target.pid}, uid=${target.uid}, " +
                        "version=${target.loadedVersionCode})"
                if (error != null) {
                    OEnhanceLog.w("热重载请求异常：target=$targetInfo", error)
                } else {
                    OEnhanceLog.i(
                        "热重载结果：target=$targetInfo, status=$status, message=${message.orEmpty()}",
                    )
                }
                if (
                    status == ModuleReloadStatus.SUCCEEDED ||
                        status == ModuleReloadStatus.SKIPPED
                ) {
                    succeeded.incrementAndGet()
                }
                if (remaining.decrementAndGet() == 0) {
                    completeBatch()
                }
            }

            try {
                reload.request(
                    target = target,
                    skippedIfUpToDate = false,
                ) { result ->
                    settle(result.status, result.message, null)
                }
            } catch (error: Throwable) {
                settle(null, error.message, error)
            }
        }

        return HotReloadStartResult.STARTED
    }

    private companion object {
        const val REQUEST_TIMEOUT_MS = 20_000L
    }
}
