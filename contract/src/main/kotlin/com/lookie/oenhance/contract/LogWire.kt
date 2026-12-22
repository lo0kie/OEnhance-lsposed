package com.lookie.oenhance.contract

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object LogWire {
    const val ACTION_COLLECT = "$MODULE_PACKAGE.LOG_COLLECT"
    const val ACTION_CHUNK = "$MODULE_PACKAGE.LOG_CHUNK"
    const val EXTRA_REQUEST_ID = "request_id"
    const val EXTRA_PROCESS = "process"
    const val EXTRA_LINES = "lines"
    const val REMOTE_FILE_PREFIX = "logs/"

    fun remoteFileName(requestId: String, process: String): String =
        "$REMOTE_FILE_PREFIX$requestId/$process.txt"

    fun encodeLines(lines: List<String>): String {
        return Json.encodeToString(lines)
    }

    fun decodeLines(raw: String?): List<String> =
        runCatching {
            if (raw.isNullOrBlank()) emptyList() else Json.decodeFromString<List<String>>(raw)
        }.getOrDefault(emptyList())
}
