package com.lookie.oenhance.contract

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsCodecTest {
    @Test
    fun `legacy schemas ignore status bar switches`() {
        val values =
            TestSettingsSource(
                ints = mapOf(KEY_SCHEMA_VERSION to 1),
                booleans =
                    mapOf(
                        KEY_STATUS_BAR_SECONDS_ENABLED to true,
                        KEY_STATUS_BAR_ICON_SORT_ENABLED to true,
                        KEY_SKIP_INSTALLER_SCAN_ENABLED to true,
                        KEY_ALLOW_SCREEN_CAPTURE_ENABLED to true,
                    ),
                strings =
                    mapOf(
                        KEY_STATUS_BAR_ICON_ORDER to "wifi|mobile",
                    ),
            )

        val decoded = SettingsCodec.decode(values)

        assertFalse(decoded.statusBarSecondsEnabled)
        assertFalse(decoded.statusBarIconSortEnabled)
        assertTrue(decoded.statusBarIconOrder.isEmpty())
        assertFalse(decoded.skipInstallerScanEnabled)
        assertTrue(decoded.allowScreenCaptureEnabled)
        assertEquals(CURRENT_SCHEMA_VERSION, decoded.schemaVersion)
    }

    @Test
    fun `encoded settings round trip without losing normalized values`() {
        val original =
            EnhancementSettings(
                statusBarSecondsEnabled = true,
                statusBarIconSortEnabled = true,
                statusBarIconOrder = listOf("wifi", "mobile", "battery"),
                statusBarIconHiddenSlots = setOf("battery"),
                statusBarIconOnlyVisibleEnabled = true,
                recentAppIconDetailsEnabled = true,
                allowScreenCaptureEnabled = true,
                darkSplashEnabled = true,
                corePatchOptions =
                    setOf(
                        CorePatchOption.ALLOW_SIGNATURE_MISMATCH,
                        CorePatchOption.USE_PREVIOUS_SIGNATURES,
                    ),
                xiaobuMaterialEnabled = true,
                xiaobuStyleOpacityPercent = 137,
                xiaobuStyleBlurRadiusPx = 240,
                uiScalePercent = 137,
                fontSizePercent = 112,
                accentColor = AccentColor.GREEN,
                language = AppLanguageMode.ZH_CN,
                hideModuleFromRecentsEnabled = true,
                revision = 9,
            )

        val encoded = SettingsCodec.encode(original)
        val decoded =
            SettingsCodec.decode(
                TestSettingsSource(
                    booleans = encoded.booleans,
                    ints = encoded.ints,
                    longs = encoded.longs,
                    strings = encoded.strings,
                ),
            )

        assertEquals(original.normalized(), decoded)
        assertEquals(135, decoded.uiScalePercent)
        assertEquals(110, decoded.fontSizePercent)
    }

    @Test
    fun `dependent core patch options are removed when their requirement is off`() {
        val settings =
            EnhancementSettings(
                corePatchOptions =
                    setOf(
                        CorePatchOption.USE_PREVIOUS_SIGNATURES,
                        CorePatchOption.BYPASS_SHARED_USER,
                    ),
            ).normalized()

        assertTrue(settings.corePatchOptions.isEmpty())
        assertEquals(
            settings,
            settings.withCorePatchOption(
                CorePatchOption.BYPASS_SHARED_USER,
                true,
            ),
        )
    }

    @Test
    fun `hook wire payload excludes module only appearance settings`() {
        val encoded =
            SettingsCodec.encodeForHooks(
                EnhancementSettings(
                    allowScreenCaptureEnabled = true,
                    xiaobuStyleOpacityPercent = 60,
                    uiScalePercent = 130,
                    themeMode = ThemeMode.DARK,
                ),
            )

        assertEquals(
            setOf(
                KEY_STATUS_BAR_ICON_ORDER,
                KEY_STATUS_BAR_ICON_HIDDEN,
            ),
            encoded.strings.keys,
        )
        assertFalse(KEY_UI_SCALE_PERCENT in encoded.ints)
        assertFalse(KEY_HIDE_MODULE_FROM_RECENTS_ENABLED in encoded.booleans)
        assertFalse(KEY_STATUS_BAR_ICON_ONLY_VISIBLE_ENABLED in encoded.booleans)
        assertTrue(KEY_XIAOBU_STYLE_OPACITY_PERCENT in encoded.ints)
        assertEquals(
            true,
            encoded.booleans[KEY_ALLOW_SCREEN_CAPTURE_ENABLED],
        )
    }

    @Test
    fun `hook wire payload keeps status bar icon order`() {
        val order = listOf("wifi", "mobile", "battery")
        val encoded =
            SettingsCodec.encodeForHooks(
                EnhancementSettings(
                    statusBarIconSortEnabled = true,
                    statusBarIconOrder = order,
                ),
            )

        assertEquals(
            "wifi|mobile|battery",
            encoded.strings[KEY_STATUS_BAR_ICON_ORDER],
        )
        assertEquals(
            true,
            encoded.booleans[KEY_STATUS_BAR_ICON_SORT_ENABLED],
        )
    }

    @Test
    fun `wire protocol accepts legacy and current versions but rejects future versions`() {
        assertTrue(SettingsCodec.isSupportedWireVersion(0))
        assertTrue(
            SettingsCodec.isSupportedWireVersion(
                SettingsCodec.CURRENT_WIRE_SCHEMA_VERSION,
            ),
        )
        assertFalse(
            SettingsCodec.isSupportedWireVersion(
                SettingsCodec.CURRENT_WIRE_SCHEMA_VERSION + 1,
            ),
        )
    }

    private class TestSettingsSource(
        private val booleans: Map<String, Boolean> = emptyMap(),
        private val ints: Map<String, Int> = emptyMap(),
        private val longs: Map<String, Long> = emptyMap(),
        private val strings: Map<String, String?> = emptyMap(),
    ) : SettingsValueSource {
        override fun getBoolean(
            key: String,
            defaultValue: Boolean,
        ): Boolean = booleans[key] ?: defaultValue

        override fun getInt(
            key: String,
            defaultValue: Int,
        ): Int = ints[key] ?: defaultValue

        override fun getLong(
            key: String,
            defaultValue: Long,
        ): Long = longs[key] ?: defaultValue

        override fun getString(
            key: String,
            defaultValue: String?,
        ): String? = if (key in strings) strings[key] else defaultValue
    }
}
