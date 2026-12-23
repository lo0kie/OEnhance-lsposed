package com.lookie.oenhance.contract

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

object LogWire {
    const val PROTOCOL_VERSION = 2
    const val ACTION_COLLECT = "$MODULE_PACKAGE.LOG_COLLECT"
    const val ACTION_CHUNK = "$MODULE_PACKAGE.LOG_CHUNK"
    const val EXTRA_REQUEST_ID = "request_id"
    const val EXTRA_PROCESS = "process"
    const val EXTRA_LINES = "lines"
    const val REMOTE_FILE_PREFIX = "logs/"

    fun remoteFileName(requestId: String, process: String): String =
        "$REMOTE_FILE_PREFIX$requestId/$process.txt"

    fun encodeRequest(request: LogRequest): String =
        buildJsonObject {
            put("protocolVersion", request.protocolVersion)
            put("requestId", request.requestId)
        }.toString()

    fun decodeRequest(raw: String?): LogRequest? {
        if (raw.isNullOrBlank()) return null
        val fields =
            runCatching {
                    Json.parseToJsonElement(raw).jsonObject
                }
                .getOrNull()
                ?: return null
        val protocolVersion =
            fields["protocolVersion"]?.jsonPrimitive?.intOrNull
                ?: return null
        val requestId =
            fields["requestId"]?.jsonPrimitive?.contentOrNull
                ?: return null
        if (protocolVersion != PROTOCOL_VERSION || requestId.isBlank()) {
            return null
        }
        return LogRequest(
            protocolVersion = protocolVersion,
            requestId = requestId,
        )
    }

    fun encodeResponse(response: LogResponse): String =
        buildJsonObject {
            put("protocolVersion", response.protocolVersion)
            put("requestId", response.requestId)
            put("hostPackage", response.hostPackage)
            put("processName", response.processName)
            put(
                "lines",
                JsonArray(response.lines.map(::JsonPrimitive)),
            )
        }.toString()

    fun decodeResponse(raw: String?): LogResponse? {
        if (raw.isNullOrBlank()) return null
        val fields =
            runCatching {
                    Json.parseToJsonElement(raw).jsonObject
                }
                .getOrNull()
                ?: return null
        val protocolVersion =
            fields["protocolVersion"]?.jsonPrimitive?.intOrNull
                ?: return null
        val requestId =
            fields["requestId"]?.jsonPrimitive?.contentOrNull
                ?: return null
        val hostPackage =
            fields["hostPackage"]?.jsonPrimitive?.contentOrNull
                ?: return null
        val processName =
            fields["processName"]?.jsonPrimitive?.contentOrNull
                ?: return null
        val lines =
            runCatching {
                    fields["lines"]
                        ?.jsonArray
                        ?.map { value -> value.jsonPrimitive.content }
                }
                .getOrNull()
                ?: return null
        if (
            protocolVersion != PROTOCOL_VERSION ||
                requestId.isBlank() ||
                hostPackage.isBlank() ||
                processName.isBlank()
        ) {
            return null
        }
        return LogResponse(
            protocolVersion = protocolVersion,
            requestId = requestId,
            hostPackage = hostPackage,
            processName = processName,
            lines = lines,
        )
    }
}

data class LogRequest(
    val protocolVersion: Int = LogWire.PROTOCOL_VERSION,
    val requestId: String,
)

data class LogResponse(
    val protocolVersion: Int = LogWire.PROTOCOL_VERSION,
    val requestId: String,
    val hostPackage: String,
    val processName: String,
    val lines: List<String>,
) {
    fun matches(
        expectedRequestId: String,
        expectedHostPackage: String,
    ): Boolean =
        protocolVersion == LogWire.PROTOCOL_VERSION &&
            requestId == expectedRequestId &&
            hostPackage == expectedHostPackage
}
