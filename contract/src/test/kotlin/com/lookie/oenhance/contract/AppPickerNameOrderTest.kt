package com.lookie.oenhance.contract

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppPickerNameOrderTest {
    private val romanizer: (String) -> String? = { input ->
        when (input) {
            "微信" -> "weixin"
            "支付宝" -> "zhifubao"
            "百度网盘" -> "baiduwangpan"
            else -> null
        }
    }

    @Test
    fun `english letters and pinyin share one alphabet index`() {
        assertEquals("A", AppPickerNameOrder.sectionKey(AppPickerNameOrder.sortKey("Alipay", romanizer)))
        assertEquals("W", AppPickerNameOrder.sectionKey(AppPickerNameOrder.sortKey("微信", romanizer)))
        assertEquals("Z", AppPickerNameOrder.sectionKey(AppPickerNameOrder.sortKey("支付宝", romanizer)))
        assertEquals("#", AppPickerNameOrder.sectionKey(AppPickerNameOrder.sortKey("123", romanizer)))
    }

    @Test
    fun `chinese precedes english within the same initial`() {
        val labels = listOf("支付宝", "微信", "Coolapk", "百度网盘", "Chrome", "WeChat")
        val sorted =
            labels.sortedWith(
                AppPickerNameOrder.comparator(
                    sortKey = { AppPickerNameOrder.sortKey(it, romanizer) },
                    label = { it },
                    tieBreak = { it },
                    collator = null,
                ),
            )
        assertEquals(listOf("百度网盘", "Chrome", "Coolapk", "微信", "WeChat", "支付宝"), sorted)
    }

    @Test
    fun `app selection keys round trip with user id`() {
        val selection = AppSelection("com.tencent.mm", 999)
        assertEquals(selection, AppSelection.fromKey(selection.key))
        assertNull(AppSelection.fromKey("invalid"))
    }
}
