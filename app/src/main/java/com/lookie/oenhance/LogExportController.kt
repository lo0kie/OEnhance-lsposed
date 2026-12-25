package com.lookie.oenhance

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.result.ActivityResultLauncher
import com.lookie.oenhance.contract.I18n
import com.lookie.oenhance.contract.ModuleRuntimeInfo
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.Strings
import java.io.OutputStreamWriter
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

internal enum class LogExportStage {
    COLLECTING,
    WRITING,
}

internal data class LogExportProgress(
    val completed: Int,
    val total: Int,
)

internal class LogExportController(
    private val activity: Activity,
    private val logChannelClient: YukiHookLogChannelClient,
    private val runtimeInfo: () -> ModuleRuntimeInfo,
    private val onStageChanged: (LogExportStage?) -> Unit,
    private val onCollectionProgress: (LogExportProgress) -> Unit,
    private val onResult: (Boolean, String) -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "OEnhanceLogExport").apply { isDaemon = true }
    }
    private var pendingBody: String? = null
    private val exporting = AtomicBoolean(false)

    fun export(launcher: ActivityResultLauncher<Intent>) {
        if (!exporting.compareAndSet(false, true)) {
            onResult(false, I18n.get(Strings.UI_LOG_EXPORT_IN_PROGRESS))
            return
        }
        OEnhanceLog.i("开始导出日志")
        val runtime = runtimeInfo()
        onCollectionProgress(LogExportProgress(0, logChannelClient.hostCount))
        onStageChanged(LogExportStage.COLLECTING)
        executor.execute {
            try {
                val header = buildHeader(runtime)
                val local = OEnhanceLog.lines()
                val remote =
                    logChannelClient.collect { progress ->
                        mainHandler.post { onCollectionProgress(progress) }
                    }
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
                    onStageChanged(null)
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
                            onStageChanged(null)
                            OEnhanceLog.w("日志导出拉起保存选择器失败", it)
                            onResult(false, I18n.get(Strings.UI_LOG_EXPORT_FAILED))
                        }
                }
            } catch (error: Throwable) {
                mainHandler.post {
                    pendingBody = null
                    exporting.set(false)
                    onStageChanged(null)
                    OEnhanceLog.w("日志导出准备失败", error)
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
        val body = pendingBody
        if (resultCode == Activity.RESULT_OK && uri != null && body != null) {
            onStageChanged(LogExportStage.WRITING)
            writeToUri(uri, body)
        } else {
            pendingBody = null
            exporting.set(false)
            onStageChanged(null)
            onResult(false, I18n.get(Strings.UI_LOG_EXPORT_CANCELLED))
        }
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
                onStageChanged(null)
                if (success) {
                    OEnhanceLog.i("日志导出完成")
                    onResult(true, I18n.get(Strings.UI_LOG_EXPORT_SUCCESS))
                } else {
                    onResult(false, I18n.get(Strings.UI_LOG_EXPORT_FAILED))
                }
            }
        }
    }

    private fun buildHeader(runtime: ModuleRuntimeInfo): String {
        val now = LocalDateTime.now().format(HEADER_TIME)
        val framework =
            if (!runtime.available) {
                "未知"
            } else {
                listOf(runtime.frameworkName, runtime.frameworkVersion)
                    .filter(String::isNotBlank)
                    .joinToString(" ")
                    .ifBlank { "未知" }
            }
        val compiledAt =
            if (runtime.compiledTimestampMillis > 0L) {
                Instant
                    .ofEpochMilli(runtime.compiledTimestampMillis)
                    .atZone(ZoneId.systemDefault())
                    .format(HEADER_TIME)
            } else {
                "未知"
            }
        return buildString {
            append("OEnhance 日志导出\n")
            append("时间：$now\n")
            append("应用：").append(activity.packageName).append("\n")
            append("设备：").append(android.os.Build.MANUFACTURER).append(" ")
            append(android.os.Build.MODEL).append("\n")
            append("Android：").append(android.os.Build.VERSION.RELEASE).append("\n")
            append("缓冲丢弃行数：").append(OEnhanceLog.droppedLines()).append("\n")
            append("Hook 框架：").append(framework)
            append(" · API ")
                .append(
                    runtime.frameworkApiVersion
                        .takeIf { api -> api >= 0 }
                        ?.toString()
                        ?: "未知",
                )
            append(" · VersionCode ")
                .append(
                    runtime.frameworkVersionCode
                        .takeIf { code -> code >= 0L }
                        ?.toString()
                        ?: "未知",
                )
                .append("\n")
            append("YukiHook 运行时：")
                .append(runtime.runtimeName.ifBlank { "未知" })
            append(" · 模块状态：").append(if (runtime.moduleActive) "已激活" else "未激活")
            append(" · 宿主环境：").append(if (runtime.hostEnvironment) "是" else "否")
            append(" · 编译时间：").append(compiledAt).append("\n")
            append("通道版本不匹配：")
                .append(
                    runtime.channelVersionMismatchPackages
                        .sorted()
                        .joinToString()
                        .ifBlank { "未发现" },
                )
                .append("\n")
        }
    }

    private fun logFileName(): String = "OEnhance-${LocalDateTime.now().format(FILE_TIME)}.txt"

    private companion object {
        val HEADER_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        val FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
    }
}
