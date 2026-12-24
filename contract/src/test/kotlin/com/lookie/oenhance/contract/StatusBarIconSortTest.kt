package com.lookie.oenhance.contract

import org.junit.Assert.assertEquals
import org.junit.Test

class StatusBarIconSortTest {
    @Test
    fun `configured slots move to front and rest stays stable`() {
        val result =
            orderStatusBarIconSlots(
                current = listOf("wifi", "mobile", "battery", "alarm_clock"),
                configured = listOf("battery", "wifi"),
            )

        assertEquals(
            listOf("battery", "wifi", "mobile", "alarm_clock"),
            result,
        )
    }

    @Test
    fun `empty configured order returns de-duplicated native order`() {
        assertEquals(
            listOf("wifi", "mobile", "battery"),
            orderStatusBarIconSlots(
                current = listOf("wifi", "mobile", "wifi", "battery"),
                configured = emptyList(),
            ),
        )
    }

    @Test
    fun `configured duplicates and unknown slots do not duplicate output`() {
        assertEquals(
            listOf("mobile", "wifi", "battery"),
            orderStatusBarIconSlots(
                current = listOf("wifi", "mobile", "battery"),
                configured = listOf("unknown", "mobile", "mobile"),
            ),
        )
    }

    @Test
    fun `resource aliases match their runtime slot names`() {
        assertEquals(
            listOf("ethernet", "airplane", "oplus_satellite", "satellite", "wifi"),
            orderStatusBarIconSlots(
                current =
                    listOf("wifi", "ethernet", "airplane", "oplus_satellite", "satellite"),
                configured =
                    listOf(
                        "status_bar_ethernet_slot",
                        "status_bar_airplane_slot",
                        "status_bar_satellite_slot",
                        "status_bar_oem_satellite",
                    ),
            ),
        )
    }

    @Test
    fun `alias matching keeps every actual slot and its raw name`() {
        val result =
            orderStatusBarIconSlots(
                current =
                    listOf(
                        "wifi",
                        "status_bar_ethernet_slot",
                        "ethernet",
                        "status_bar_airplane_slot",
                        "airplane",
                    ),
                configured =
                    listOf(
                        "status_bar_ethernet_slot",
                        "airplane",
                    ),
            )

        assertEquals(
            listOf(
                "status_bar_ethernet_slot",
                "ethernet",
                "status_bar_airplane_slot",
                "airplane",
                "wifi",
            ),
            result,
        )
    }

    @Test
    fun `default order contains 49 unique slots`() {
        assertEquals(49, DEFAULT_STATUS_BAR_ICON_ORDER.size)
        assertEquals(
            DEFAULT_STATUS_BAR_ICON_ORDER.size,
            DEFAULT_STATUS_BAR_ICON_ORDER.distinct().size,
        )
    }
}
