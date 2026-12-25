package com.lookie.oenhance.contract

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsTransferCodecTest {
    @Test
    fun `settings transfer round trips through normalized settings codec`() {
        val original =
            EnhancementSettings(
                statusBarSecondsEnabled = true,
                statusBarIconSortEnabled = true,
                statusBarIconOrder = listOf("wifi", "battery"),
                statusBarIconMovedSlots = setOf("wifi"),
                statusBarIconHiddenSlots = setOf("battery"),
                themeMode = ThemeMode.DARK,
                accentColor = AccentColor.PINK,
                uiScalePercent = 110,
                fontSizePercent = 115,
                language = AppLanguageMode.ZH_CN,
            )

        val decoded =
            SettingsTransferCodec.decode(SettingsTransferCodec.encode(original)).getOrThrow()

        assertEquals(original.normalized(), decoded)
    }

    @Test
    fun `settings transfer rejects malformed and foreign files`() {
        assertTrue(SettingsTransferCodec.decode("not json").isFailure)
        assertTrue(
            SettingsTransferCodec.decode(
                """{"format":"other","formatVersion":1,"settings":{}}""",
            ).isFailure,
        )
        assertTrue(
            SettingsTransferCodec.decode(
                """{"format":"oenhance-settings","formatVersion":2,"settings":{}}""",
            ).isFailure,
        )
        assertTrue(
            SettingsTransferCodec.decode(
                """{"format":"oenhance-settings","formatVersion":1}""",
            ).isFailure,
        )
        assertTrue(
            SettingsTransferCodec.decode(
                """{"format":"oenhance-settings","formatVersion":1,"settings":{}}""",
            ).isFailure,
        )
        assertTrue(
            SettingsTransferCodec.decode(
                """{"format":"oenhance-settings","formatVersion":1,"settings":{"schema_version":36,"ui_scale_percent":"oops"}}""",
            ).isFailure,
        )
    }
}
