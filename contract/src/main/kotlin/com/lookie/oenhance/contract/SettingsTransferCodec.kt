package com.lookie.oenhance.contract

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/**
 * JSON backup format for user settings. It wraps the same encoded key-value
 * pairs used by SharedPreferences, so import passes through the single
 * SettingsCodec validation/normalization path.
 */
object SettingsTransferCodec {
    const val FORMAT = "oenhance-settings"
    const val FORMAT_VERSION = 1
    private const val MAX_INPUT_CHARS = 1_000_000

    private const val FIELD_FORMAT = "format"
    private const val FIELD_FORMAT_VERSION = "formatVersion"
    private const val FIELD_SETTINGS = "settings"

    fun encode(settings: EnhancementSettings): String {
        val encoded = SettingsCodec.encode(settings)
        val settingsJson =
            buildJsonObject {
                encoded.booleans.forEach { (key, value) -> put(key, value) }
                encoded.ints.forEach { (key, value) -> put(key, value) }
                encoded.longs.forEach { (key, value) -> put(key, value) }
                encoded.strings.forEach { (key, value) ->
                    if (value == null) put(key, JsonNull) else put(key, value)
                }
            }
        return buildJsonObject {
            put(FIELD_FORMAT, FORMAT)
            put(FIELD_FORMAT_VERSION, FORMAT_VERSION)
            put(FIELD_SETTINGS, settingsJson)
        }.toString()
    }

    fun decode(raw: String): Result<EnhancementSettings> =
        runCatching {
            require(raw.length <= MAX_INPUT_CHARS) { "配置文件过大" }
            val root = Json.parseToJsonElement(raw).jsonObject
            require(
                (root[FIELD_FORMAT] as? JsonPrimitive)?.contentOrNull == FORMAT,
            ) { "不是 OEnhance 配置导出文件" }
            val formatVersion =
                (root[FIELD_FORMAT_VERSION] as? JsonPrimitive)?.intOrNull
                    ?: error("缺少 formatVersion")
            require(formatVersion == FORMAT_VERSION) {
                "不支持的配置导出格式版本：$formatVersion"
            }
            val settingsJson = root[FIELD_SETTINGS]?.jsonObject ?: error("缺少 settings")
            val schemaVersion =
                (settingsJson[KEY_SCHEMA_VERSION] as? JsonPrimitive)?.intOrNull
                    ?: error("缺少 settings.schema_version")
            require(schemaVersion in 1..CURRENT_SCHEMA_VERSION) {
                "不支持的设置 schema 版本：$schemaVersion"
            }
            val decoded = SettingsCodec.decode(JsonSettingsSource(settingsJson))
            decoded
        }

    private class JsonSettingsSource(
        private val values: JsonObject,
    ) : SettingsValueSource {
        private fun primitive(key: String): JsonPrimitive {
            val value = values[key]
            return value as? JsonPrimitive ?: error("设置项类型错误：$key")
        }

        override fun getBoolean(key: String, defaultValue: Boolean): Boolean {
            val value = values[key] ?: return defaultValue
            val primitive = value as? JsonPrimitive ?: error("设置项类型错误：$key")
            require(!primitive.isString) { "设置项类型错误：$key" }
            return primitive.booleanOrNull ?: error("设置项类型错误：$key")
        }

        override fun getInt(key: String, defaultValue: Int): Int {
            val value = values[key] ?: return defaultValue
            val primitive = value as? JsonPrimitive ?: error("设置项类型错误：$key")
            require(!primitive.isString) { "设置项类型错误：$key" }
            return primitive.intOrNull ?: error("设置项类型错误：$key")
        }

        override fun getLong(key: String, defaultValue: Long): Long {
            val value = values[key] ?: return defaultValue
            val primitive = value as? JsonPrimitive ?: error("设置项类型错误：$key")
            require(!primitive.isString) { "设置项类型错误：$key" }
            return primitive.longOrNull ?: error("设置项类型错误：$key")
        }

        override fun getString(key: String, defaultValue: String?): String? {
            val value = values[key] ?: return defaultValue
            if (value is JsonNull) return null
            val primitive = value as? JsonPrimitive ?: error("设置项类型错误：$key")
            require(primitive.isString) { "设置项类型错误：$key" }
            return primitive.contentOrNull ?: defaultValue
        }
    }
}
