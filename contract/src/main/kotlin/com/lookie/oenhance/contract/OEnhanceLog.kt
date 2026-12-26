package com.lookie.oenhance.contract

import java.io.PrintWriter
import java.io.StringWriter
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.ArrayDeque
import java.util.logging.Level
import java.util.logging.Logger

object OEnhanceLog {
    const val TAG = "OEnhance"

    @PublishedApi
    @Volatile
    internal var verboseLoggingState: Boolean = false

    fun setVerboseLoggingEnabled(enabled: Boolean) {
        verboseLoggingState = enabled
    }

    private const val BUFFER_MAX = 1200
    private const val STACK_MAX = 8000
    private val buffer = ArrayDeque<String>(BUFFER_MAX)
    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
    private val logger: Logger = Logger.getLogger(TAG)
    private val lock = Any()
    private var dropped = 0L
    @Volatile private var lastStack: String? = null
    @Volatile private var moduleSink: ((Int, String, String, Throwable?) -> Unit)? = null

    fun bindModuleSink(sink: (Int, String, String, Throwable?) -> Unit) {
        moduleSink = sink
    }

    @Suppress("NOTHING_TO_INLINE")
    inline fun d(message: String) {
        if (verboseLoggingState) write(DEBUG, message, null)
    }

    @Suppress("NOTHING_TO_INLINE")
    inline fun d(message: () -> String) {
        if (verboseLoggingState) write(DEBUG, message(), null)
    }

    fun i(message: String) = write(INFO, message, null)

    fun w(
        message: String,
        error: Throwable? = null,
    ) = write(WARN, message, error)

    fun e(
        message: String,
        error: Throwable? = null,
    ) = write(ERROR, message, error)

    fun guard(
        what: String,
        note: String = "不影响系统",
        onError: () -> Unit = {},
        block: () -> Unit,
    ) {
        try {
            block()
        } catch (error: Throwable) {
            e("「$what」失败（已忽略，$note）：${error.javaClass.simpleName}", error)
            onError()
        }
    }

    fun snapshot(): String = synchronized(lock) { buffer.joinToString("\n") }

    fun lines(): List<String> = synchronized(lock) { ArrayList(buffer) }

    fun droppedLines(): Long = synchronized(lock) { dropped }

    fun lastStack(): String? = lastStack

    fun write(
        priority: Int,
        message: String,
        error: Throwable?,
    ) {
        val text = message + if (error == null) "" else " | ${causeChain(error)}"
        synchronized(lock) {
            buffer.addLast("${level(priority)} ${LocalDateTime.now().format(formatter)} $text")
            while (buffer.size > BUFFER_MAX) {
                buffer.removeFirst()
                dropped += 1
            }
        }
        if (error != null) {
            lastStack = clipStack("$message\n${stackTrace(error)}")
        }
        ignoreFailure {
            logger.log(priority.toLogLevel(), text, error)
        }
        ignoreFailure {
            moduleSink?.invoke(priority, TAG, message, error)
        }
    }

    const val DEBUG: Int = 3
    const val INFO: Int = 4
    const val WARN: Int = 5
    const val ERROR: Int = 6

    private fun Int.toLogLevel(): Level =
        when (this) {
            DEBUG -> Level.FINE
            INFO -> Level.INFO
            WARN -> Level.WARNING
            ERROR -> Level.SEVERE
            else -> Level.INFO
        }

    private fun level(priority: Int): String =
        when (priority) {
            DEBUG -> "D"
            INFO -> "I"
            WARN -> "W"
            ERROR -> "E"
            else -> "?"
        }

    private fun causeChain(root: Throwable): String =
        buildString {
            var current: Throwable? = root
            var depth = 0
            while (current != null && depth < 4) {
                if (depth > 0) append(" <- ")
                append(current.javaClass.name)
                append(": ")
                append(current.message ?: "-")
                current = current.cause
                depth++
            }
        }

    private fun stackTrace(error: Throwable): String =
        StringWriter().use { writer ->
            error.printStackTrace(PrintWriter(writer))
            writer.toString()
        }

    private fun clipStack(text: String): String {
        if (text.length <= STACK_MAX) return text
        val marker = "\n…（中段已截断，原文 ${text.length} 字符）…\n"
        val tail = STACK_MAX / 3
        return text.take(STACK_MAX - tail - marker.length) + marker + text.takeLast(tail)
    }
}

private inline fun ignoreFailure(block: () -> Unit) {
    try {
        block()
    } catch (_: Throwable) {}
}
