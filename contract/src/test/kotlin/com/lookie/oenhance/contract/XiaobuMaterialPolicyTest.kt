package com.lookie.oenhance.contract

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class XiaobuMaterialPolicyTest {
    @Test
    fun `smart corners keep search native and tighten chat`() {
        assertEquals(
            -1,
            radius(searchAction = true),
        )
        assertEquals(
            -1,
            radius(previewApp = true),
        )
        assertEquals(
            0,
            radius(sendAction = true, multiline = true),
        )
        assertEquals(
            12,
            radius(multiline = true),
        )
        assertEquals(
            0,
            radius(),
        )
    }

    @Test
    fun `smart corners respect master smart and app scope`() {
        assertEquals(-1, radius(enabled = false, multiline = true))
        assertEquals(-1, radius(thirdPartyApp = false, multiline = true))
        assertEquals(0, radius(smartCornersEnabled = false, multiline = true))
    }

    @Test
    fun `material opacity leaves color channels untouched`() {
        val source = floatArrayOf(0.25f, 0.5f, 0.75f, 0.6f)

        assertArrayEquals(
            floatArrayOf(0.25f, 0.5f, 0.75f, 0.35f),
            XiaobuMaterialPolicy.withOpacity(source, 35),
            0.00001f,
        )
        assertArrayEquals(
            source,
            XiaobuMaterialPolicy.withOpacity(source, -1),
            0f,
        )
    }

    private fun radius(
        enabled: Boolean = true,
        smartCornersEnabled: Boolean = true,
        thirdPartyApp: Boolean = true,
        previewApp: Boolean = false,
        searchAction: Boolean = false,
        sendAction: Boolean = false,
        multiline: Boolean = false,
    ): Int =
        XiaobuMaterialPolicy.cornerRadiusDp(
            enabled = enabled,
            smartCornersEnabled = smartCornersEnabled,
            thirdPartyApp = thirdPartyApp,
            previewApp = previewApp,
            searchAction = searchAction,
            sendAction = sendAction,
            multiline = multiline,
        )
}
