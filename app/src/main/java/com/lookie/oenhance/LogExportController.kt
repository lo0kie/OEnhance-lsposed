package com.lookie.oenhance

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.result.ActivityResultLauncher
import com.highcapable.yukihookapi.hook.factory.dataChannel
import com.highcapable.yukihookapi.hook.xposed.channel.data.ChannelData
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.LogWire
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.Strings
import java.io.OutputStreamWriter
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class LogExportController(
    private val activity: Activity,
    private val onResult: (Boolean, String) -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "OEnhanceLogExport").apply { isDaemon = true }
    }
    private var pendingBody: String? = null
    private val exporting = AtomicBoolean(false)
    private val channelNamespaces =
        LOG_HOST_PACKAGES.associateWith { hostPackage ->
            activity.applicationContext.dataChannel(hostPackage)
        }
    private val channelResponses = mutableMapOf<String, List<String>>()
    private val channelPending = mutableSetOf<String>()
    private var activeRequestId: String? = null

    init {
        channelNamespaces.forEach { (hostPackage, namespace) ->
            namespace.with {
                wait(ChannelData(LOG_RESPONSE_KEY, "")) { lines ->
                    val safeProcess = hostPackage.replace(Regex("[^A-Za-z0-9_.-]"), "_")
                    synchronized(this@LogExportController) {
                        if (activeRequestId == null) return@synchronized
                        channelResponses[safeProcess] = LogWire.decodeLines(lines)
                        channelPending.remove(hostPackage)
                    }
                    OEnhanceLog.i("YukiHook 日志响应已收集：$safeProcess")
                }
            }
        }
    }

    fun export(launcher: ActivityResultLauncher<Intent>) {
        if (!exporting.compareAndSet(false, true)) {
            onResult(false, I18n.get(Strings.UI_LOG_EXPORT_IN_PROGRESS))
            return
        }
        OEnhanceLog.i("开始导出日志")
        executor.execute {
            val header = buildHeader()
            val local = OEnhanceLog.lines()
            val remote = collectRemote()
            val body = buildString {
                append(header)
                append("\n==== 设置进程 ====\n")
                append(local.joinToString("\n"))
                append("\n")
                remote.forEach { (process, lines) ->
                    append("\n==== $process ====\n")
                    append(lines.joinToString("\n"))
                    append("\n")
                }
                OEnhanceLog.lastStack()?.let { stack ->
                    append("\n==== 设置进程最近一次异常 ====\n")
                    append(stack)
                    append("\n")
                }
            }
            mainHandler.post {
                pendingBody = body
                val intent =
                    Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TITLE, logFileName())
                    }
                runCatching { launcher.launch(intent) }
                    .onFailure {
                        pendingBody = null
                        exporting.set(false)
                        OEnhanceLog.w("日志导出拉起保存选择器失败", it)
                        onResult(false, I18n.get(Strings.UI_LOG_EXPORT_FAILED))
                    }
            }
        }
    }

    fun handleResult(
        resultCode: Int,
        data: Intent?,
    ) {
        val uri = data?.data
        if (resultCode == Activity.RESULT_OK && uri != null) {
            pendingBody?.let { body -> writeToUri(uri, body) }
        } else {
            pendingBody = null
            exporting.set(false)
            onResult(false, I18n.get(Strings.UI_LOG_EXPORT_CANCELLED))
        }
    }

    private fun collectRemote(): Map<String, List<String>> {
        val requestId = UUID.randomUUID().toString()
        return runCatching {
            synchronized(this) {
                channelResponses.clear()
                channelPending.clear()
                channelPending.addAll(LOG_HOST_PACKAGES)
                activeRequestId = requestId
            }
            channelNamespaces.forEach { (hostPackage, namespace) ->
                namespace.put(
                    ChannelData(LogWire.ACTION_COLLECT, requestId),
                )
            }
            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(COLLECT_WAIT_SECONDS)
            while (System.nanoTime() < deadline) {
                val pendingCount = synchronized(this) { channelPending.size }
                if (pendingCount == 0) break
                Thread.sleep(COLLECT_POLL_MS)
            }
            synchronized(this) {
                activeRequestId = null
                channelPending.clear()
                channelResponses.toMap()
            }
        }.onFailure { OEnhanceLog.w("收集注入侧日志失败，仅导出设置进程日志", it) }
            .getOrDefault(emptyMap())
            .also { synchronized(this) { activeRequestId = null } }
    }

    private fun writeToUri(uri: Uri, body: String) {
        executor.execute {
            val success =
                runCatching {
                    activity.contentResolver.openOutputStream(uri)?.use { stream ->
                        OutputStreamWriter(stream, Charsets.UTF_8).use { writer ->
                            writer.write(body)
                            writer.flush()
                        }
                    } ?: error("无法打开输出流")
                    true
                }.onFailure { OEnhanceLog.w("日志导出写文件失败", it) }
                    .getOrDefault(false)
            pendingBody = null
            mainHandler.post {
                if (success) {
                    OEnhanceLog.i("日志导出完成")
                    onResult(true, I18n.get(Strings.UI_LOG_EXPORT_SUCCESS))
                } else {
                    onResult(false, I18n.get(Strings.UI_LOG_EXPORT_FAILED))
                }
            }
        }
    }

    private fun buildHeader(): String {
        val now = LocalDateTime.now().format(HEADER_TIME)
        return buildString {
            append("OEnhance 日志导出\n")
            append("时间：$now\n")
            append("应用：").append(activity.packageName).append("\n")
            append("设备：").append(android.os.Build.MANUFACTURER).append(" ")
            append(android.os.Build.MODEL).append("\n")
            append("Android：").append(android.os.Build.VERSION.RELEASE).append("\n")
            append("缓冲丢弃行数：").append(OEnhanceLog.droppedLines()).append("\n")
        }
    }

    private fun logFileName(): String = "OEnhance-${LocalDateTime.now().format(FILE_TIME)}.txt"

    private companion object {
        const val LOG_RESPONSE_KEY = "oenhance_log_response"
        val LOG_HOST_PACKAGES =
            listOf(
                "com.android.systemui",
                "com.android.settings",
                "com.android.packageinstaller",
                "com.oplus.subsys",
                "com.oplus.nas",
            )
        const val COLLECT_WAIT_SECONDS = 4L
        const val COLLECT_POLL_MS = 100L
        val HEADER_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        val FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
    }
}
