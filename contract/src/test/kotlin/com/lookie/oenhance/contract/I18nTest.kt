package com.lookie.oenhance.contract

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class I18nTest {
    @Test
    fun `every generated key exists in the chinese dictionary`() {
        val keys =
            Strings::class.java
                .declaredFields
                .filter { it.type == String::class.java }
                .map { it.get(null) as String }
                .toSet()
        val dictionary = requireNotNull(DictionaryLoader.read("zh-CN.json"))

        assertTrue(keys.isNotEmpty())
        assertEquals(keys, dictionary.keys)
    }

    @Test
    fun `loads and formats chinese copy`() {
        assertEquals("重置", I18n.get(Strings.UI_RESET))
        assertEquals("时分秒 (保持)", I18n.get(Strings.HOST_STATUS_BAR_CLOCK_SECONDS_KEEP))

        val result =
            I18n.format(
                Strings.UI_PLATFORM_SUMMARY,
                "manufacturer" to "OnePlus",
                "model" to "PLK110",
                "android" to "17",
                "rom" to "TEST",
            )

        assertEquals("OnePlus PLK110 · Android 17 · TEST", result)
    }

    @Test
    fun `missing key falls back to the key itself`() {
        assertEquals("missing.key", I18n.get("missing.key"))
    }
}
