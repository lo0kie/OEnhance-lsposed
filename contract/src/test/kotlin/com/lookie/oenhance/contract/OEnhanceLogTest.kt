package com.lookie.oenhance.contract

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OEnhanceLogTest {
    @Test
    fun `detailed log is emitted only while verbose logging is enabled`() {
        var evaluated = false
        val before = OEnhanceLog.lines().size
        OEnhanceLog.d {
            evaluated = true
            "verbose-log-test-disabled"
        }
        assertFalse(evaluated)
        assertEquals(before, OEnhanceLog.lines().size)

        OEnhanceLog.setVerboseLoggingEnabled(true)
        try {
            OEnhanceLog.d("verbose-log-test-enabled")
            assertTrue(
                OEnhanceLog.lines().any { line ->
                    line.contains("verbose-log-test-enabled")
                },
            )
        } finally {
            OEnhanceLog.setVerboseLoggingEnabled(false)
        }

        val afterDisable = OEnhanceLog.lines().size
        OEnhanceLog.d("verbose-log-test-after-disable")
        assertEquals(afterDisable, OEnhanceLog.lines().size)
    }
}
