package com.lookie.oenhance.contract

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class I18nTest {
    @Test
    fun `all generated string constants are listed in ALL_KEYS`() {
        val constants =
            Strings::class.java.declaredFields
                .filter { it.type == String::class.java }
                .map { it.get(null) as String }
                .toSet()

        assertTrue(constants.isNotEmpty())
        assertEquals(constants, Strings.ALL_KEYS.toSet())
    }

    @Test
    fun `reads and formats the installed resource bridge dictionary`() {
        I18n.installUiBridge(
            read = { mapOf("demo.title" to "标题 {name}") },
            onChanged = {},
        )

        assertEquals("标题 A", I18n.format("demo.title", "name" to "A"))
        assertEquals("missing.key", I18n.get("missing.key"))
    }
}
