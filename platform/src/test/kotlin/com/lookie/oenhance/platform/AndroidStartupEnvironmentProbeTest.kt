package com.lookie.oenhance.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AndroidStartupEnvironmentProbeTest {
    @Test
    fun `reads ColorOS version from a ColorOS display identifier`() {
        assertEquals(
            "17.0.2.301",
            AndroidStartupEnvironmentProbe.parseColorOsVersion(
                "PLK110_17.0.2.301(CN01)",
            ),
        )
    }

    @Test
    fun `rejects display identifiers without a numeric OS version`() {
        assertNull(
            AndroidStartupEnvironmentProbe.parseColorOsVersion(
                "generic",
            ),
        )
    }
}
