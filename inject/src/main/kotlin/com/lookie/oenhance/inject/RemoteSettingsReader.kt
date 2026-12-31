package com.lookie.oenhance.inject

import android.os.SystemClock
import com.highcapable.yukihookapi.hook.xposed.preference.YukiHookPreferences
import com.lookie.oenhance.contract.AppSelectionKey
import com.lookie.oenhance.contract.CorePatchOption
import com.lookie.oenhance.contract.EnhancementFeature
import com.lookie.oenhance.contract.EnhancementSettings
import com.lookie.oenhance.contract.OEnhanceLog
import com.lookie.oenhance.contract.SettingsCodec
import com.lookie.oenhance.contract.SettingsValueSource
import com.lookie.oenhance.contract.XiaobuFontWeightMode
import java.util.concurrent.atomic.AtomicBoolean

internal class RemoteSettingsReader(
    private val preferences: YukiHookPreferences,
) {
    private val unsupportedWireLogged = AtomicBoolean(false)
    private val lock = Any()

    @Volatile private var cached: CachedSnapshot? = null
    @Volatile private var lastAutomaticCacheInvalidationAt = 0L

    fun snapshot(): EnhancementSettings = cached?.settings ?: refresh()

    fun refresh(): EnhancementSettings {
        if (
            SystemClock.elapsedRealtime() - lastAutomaticCacheInvalidationAt >=
                REMOTE_PREFERENCE_CACHE_TTL_MILLIS
        ) {
            lastAutomaticCacheInvalidationAt = SystemClock.elapsedRealtime()
            invalidateLibXposedPreferenceCaches()
        }
        if (!preferences.isAvailable) {
            cached = null
            return applyVerboseLogging(EnhancementSettings())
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
            return applyVerboseLogging(EnhancementSettings())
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
        }?.let { return applyVerboseLogging(it.settings) }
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
                    return@synchronized applyVerboseLogging(current.settings)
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
        return applyVerboseLogging(result)
    }

    private fun applyVerboseLogging(settings: EnhancementSettings): EnhancementSettings {
        OEnhanceLog.setVerboseLoggingEnabled(settings.verboseLogEnabled)
        return settings
    }

    fun forceReloadFromService(): EnhancementSettings {
        lastAutomaticCacheInvalidationAt = SystemClock.elapsedRealtime()
        invalidateLibXposedPreferenceCaches()
        return refresh()
    }

    private fun invalidateLibXposedPreferenceCaches() {
        runCatching {
                val hostClass =
                    Class.forName(
                        "com.highcapable.yukihookapi.runtime.libxposed.LibXposedPreferences\$Host",
                    )
                val apiField =
                    hostClass.getDeclaredField("xposedApi").apply { isAccessible = true }
                var cursor: Any? = apiField.get(null)
                var cleared = false
                repeat(4) {
                    val type = cursor?.javaClass ?: return@repeat
                    val cacheField = findDeclaredField(type, "f")
                    if (cacheField != null) {
                        cacheField.isAccessible = true
                        (cacheField.get(cursor) as? MutableMap<*, *>)?.clear()
                        cleared = true
                        return@repeat
                    }
                    val baseField = findDeclaredField(type, "mBase") ?: return@repeat
                    baseField.isAccessible = true
                    cursor = baseField.get(cursor)
                }
                check(cleared) { "找不到 XposedInterface 的远程偏好缓存字段" }
                val hostCacheField =
                    hostClass.getDeclaredField("preferences").apply { isAccessible = true }
                (hostCacheField.get(null) as? MutableMap<*, *>)?.clear()
            }
            .onFailure { error ->
                OEnhanceLog.w("刷新远程配置缓存失败", error)
            }
    }

    private fun findDeclaredField(
        type: Class<*>,
        name: String,
    ): java.lang.reflect.Field? {
        var current: Class<*>? = type
        while (current != null) {
            try {
                return current.getDeclaredField(name)
            } catch (_: NoSuchFieldException) {
                current = current.superclass
            }
        }
        return null
    }

    fun isAvailable(): Boolean = preferences.isAvailable

    fun isEffective(feature: EnhancementFeature): Boolean =
        snapshot().isFeatureEnabled(feature)

    fun isAppSelected(
        key: AppSelectionKey,
        packageName: String,
        userId: Int?,
    ): Boolean =
        snapshot().isAppSelected(key, packageName, userId)

    fun isAllowScreenCaptureEnabled(): Boolean =
        snapshot().allowScreenCaptureEnabled

    fun isCorePatchEnabled(option: CorePatchOption): Boolean =
        snapshot().isCorePatchEnabled(option)

    fun xiaobuMaterialSnapshot(): XiaobuMaterialSnapshot {
        val settings = refresh()
        return XiaobuMaterialSnapshot(
            enabled = settings.xiaobuMaterialEnabled,
            smartCornersEnabled = settings.xiaobuSmartCornersEnabled,
            customStyleEnabled = settings.xiaobuCustomStyleEnabled,
            styleOpacityPercent = settings.xiaobuStyleOpacityPercent,
            styleBlurRadiusPx = settings.xiaobuStyleBlurRadiusPx,
            fontWeightMode = settings.xiaobuFontWeightMode,
            fontWeight = settings.xiaobuFontWeight,
        )
    }

    private data class CachedSnapshot(
        val wireVersion: Int,
        val loadedAt: Long,
        val settings: EnhancementSettings,
    )

    private companion object {
        const val LEGACY_CACHE_TTL_MILLIS = 250L
        const val REMOTE_PREFERENCE_CACHE_TTL_MILLIS = 5_000L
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
    val fontWeightMode: XiaobuFontWeightMode = XiaobuFontWeightMode.OFF,
    val fontWeight: Int = com.lookie.oenhance.contract.XIAOBU_FONT_WEIGHT_DEFAULT,
) {
    val fontWeightEnabled: Boolean
        get() = fontWeightMode != XiaobuFontWeightMode.OFF
}
