package com.lookie.oenhance.contract

import org.junit.Assert.assertEquals
import org.junit.Test

class StatusBarVisibleIconsWireTest {
    @Test
    fun `visible icon payload keeps unique slots`() {
        val encoded =
            StatusBarVisibleIconsWire.encode(
                listOf("wifi", "battery", "wifi", " network_speed "),
            )

        assertEquals("wifi|battery|network_speed", encoded)
        assertEquals(
            setOf("wifi", "battery", "network_speed"),
            StatusBarVisibleIconsWire.decode(encoded),
        )
    }
}
