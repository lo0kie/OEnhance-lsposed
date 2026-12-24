package com.lookie.oenhance.inject

import android.os.SystemClock
import com.highcapable.yukihookapi.hook.xposed.preference.YukiHookPreferences
import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.SettingsCodec
import com.lookie.oenhance.contract.SettingsValueSource
import java.util.concurrent.atomic.AtomicBoolean

internal class RemoteSettingsReader(
    private val preferences: YukiHookPreferences,
) {
    private val unsupportedWireLogged = AtomicBoolean(false)
    private val lock = Any()

    @Volatile private var cached: CachedSnapshot? = null

    fun snapshot(): EnhancementSettings = cached?.settings ?: refresh()

    fun refresh(): EnhancementSettings {
        if (!preferences.isAvailable) {
            cached = null
            return EnhancementSettings()
        }
        val wireVersion =
            preferences.getInt(
                SettingsCodec.KEY_WIRE_SCHEMA_VERSION,
                0,
            )
        if (!SettingsCodec.isSupportedWireVersion(wireVersion)) {
            if (unsupportedWireLogged.compareAndSet(false, true)) {
                OEnhanceLog.w(
                    "远程配置协议过新，保持安全默认值：wire=$wireVersion, " +
                        "supported=${SettingsCodec.CURRENT_WIRE_SCHEMA_VERSION}",
                )
            }
            cached = null
            return EnhancementSettings()
        }
        val revision =
            preferences.getLong(
                SettingsCodec.KEY_SETTINGS_REVISION,
                0,
            )
        val now = SystemClock.elapsedRealtime()
        cached?.takeIf { entry ->
            entry.wireVersion == wireVersion &&
                (
                    (
                        wireVersion >=
                            SettingsCodec.CURRENT_WIRE_SCHEMA_VERSION &&
                            entry.settings.revision == revision
                        ) ||
                        now - entry.loadedAt < LEGACY_CACHE_TTL_MILLIS
                )
        }?.let { return it.settings }
        val result =
            synchronized(lock) {
                val current = cached
                val synchronizedNow = SystemClock.elapsedRealtime()
                if (
                    current != null &&
                        current.wireVersion == wireVersion &&
                        (
                            (
                                wireVersion >=
                                    SettingsCodec.CURRENT_WIRE_SCHEMA_VERSION &&
                                    current.settings.revision == revision
                                ) ||
                                (
                                    wireVersion <
                                        SettingsCodec.CURRENT_WIRE_SCHEMA_VERSION &&
                                        synchronizedNow - current.loadedAt <
                                        LEGACY_CACHE_TTL_MILLIS
                                    )
                            )
                ) {
                    return@synchronized current.settings
                }
                val loaded =
                    SettingsCodec.decode(
                        YukiHookPreferencesValueSource(preferences),
                    )
                if (current?.settings?.revision != loaded.revision) {
                    OEnhanceLog.i(
                        "远程配置刷新：revision=" +
                            "${current?.settings?.revision ?: -1} -> ${loaded.revision}",
                    )
                }
                cached =
                    CachedSnapshot(
                        wireVersion = wireVersion,
                        loadedAt = synchronizedNow,
                        settings = loaded,
                    )
                loaded
            }
        return result
    }

    fun isAvailable(): Boolean = preferences.isAvailable

    fun isEffective(feature: EnhancementFeature): Boolean =
        snapshot().isFeatureEnabled(feature)

    fun isAllowScreenCaptureEnabled(): Boolean =
        snapshot().allowScreenCaptureEnabled

    fun isCorePatchEnabled(option: CorePatchOption): Boolean =
        snapshot().isCorePatchEnabled(option)

    fun xiaobuMaterialSnapshot(): XiaobuMaterialSnapshot {
        val settings = snapshot()
        return XiaobuMaterialSnapshot(
            enabled = settings.xiaobuMaterialEnabled,
            smartCornersEnabled = settings.xiaobuSmartCornersEnabled,
            customStyleEnabled = settings.xiaobuCustomStyleEnabled,
            styleOpacityPercent = settings.xiaobuStyleOpacityPercent,
            styleBlurRadiusPx = settings.xiaobuStyleBlurRadiusPx,
        )
    }

    private data class CachedSnapshot(
        val wireVersion: Int,
        val loadedAt: Long,
        val settings: EnhancementSettings,
    )

    private companion object {
        const val LEGACY_CACHE_TTL_MILLIS = 250L
    }
}

private class YukiHookPreferencesValueSource(
    private val preferences: YukiHookPreferences,
) : SettingsValueSource {
    override fun getBoolean(
        key: String,
        defaultValue: Boolean,
    ): Boolean = preferences.getBoolean(key, defaultValue)

    override fun getInt(
        key: String,
        defaultValue: Int,
    ): Int = preferences.getInt(key, defaultValue)

    override fun getLong(
        key: String,
        defaultValue: Long,
    ): Long = preferences.getLong(key, defaultValue)

    override fun getString(
        key: String,
        defaultValue: String?,
    ): String? {
        val stored = preferences.getString(key, defaultValue.orEmpty())
        return if (defaultValue == null && stored.isEmpty()) null else stored
    }
}

internal data class XiaobuMaterialSnapshot(
    val enabled: Boolean = false,
    val smartCornersEnabled: Boolean = true,
    val customStyleEnabled: Boolean = true,
    val styleOpacityPercent: Int = -1,
    val styleBlurRadiusPx: Int = -1,
)
