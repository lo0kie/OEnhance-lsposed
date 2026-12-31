package com.lookie.oenhance.contract

interface SettingsValueSource {
    fun getBoolean(
        key: String,
        defaultValue: Boolean,
    ): Boolean

    fun getInt(
        key: String,
        defaultValue: Int,
    ): Int

    fun getLong(
        key: String,
        defaultValue: Long,
    ): Long

    fun getString(
        key: String,
        defaultValue: String?,
    ): String?
}

data class EncodedSettings(
    val booleans: Map<String, Boolean>,
    val ints: Map<String, Int>,
    val longs: Map<String, Long>,
    val strings: Map<String, String?>,
)

object SettingsCodec {
    const val CURRENT_WIRE_SCHEMA_VERSION = 2
    const val KEY_SETTINGS_REVISION = "settings_revision"
    const val KEY_WIRE_SCHEMA_VERSION = "hook_wire_schema_version"

    fun isSupportedWireVersion(version: Int): Boolean =
        version in 0..CURRENT_WIRE_SCHEMA_VERSION

    fun decode(source: SettingsValueSource): EnhancementSettings =
        decodeSettings(source)

    fun encode(settings: EnhancementSettings): EncodedSettings =
        encodeSettings(settings)

    fun encodeForHooks(settings: EnhancementSettings): EncodedSettings =
        encodeSettingsForHooks(settings)
}
