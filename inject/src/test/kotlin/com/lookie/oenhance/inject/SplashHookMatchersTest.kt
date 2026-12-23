package com.lookie.oenhance.inject

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SplashHookMatchersTest {
    @Test
    fun `accepts both fluent and void window background color setters`() {
        assertTrue(
            isSplashWindowBackgroundColorMethod(
                FluentSplashBuilder::class.java.getDeclaredMethod(
                    "setWindowBGColor",
                    Int::class.javaPrimitiveType,
                ),
            ),
        )
        assertTrue(
            isSplashWindowBackgroundColorMethod(
                VoidSplashBuilder::class.java.getDeclaredMethod(
                    "setWindowBGColor",
                    Int::class.javaPrimitiveType,
                ),
            ),
        )
    }

    @Test
    fun `rejects wrong parameter and unrelated methods`() {
        assertFalse(
            isSplashWindowBackgroundColorMethod(
                WrongSplashBuilder::class.java.getDeclaredMethod(
                    "setWindowBGColor",
                    Long::class.javaPrimitiveType,
                ),
            ),
        )
        assertFalse(
            isSplashWindowBackgroundColorMethod(
                WrongSplashBuilder::class.java.getDeclaredMethod(
                    "other",
                    Int::class.javaPrimitiveType,
                ),
            ),
        )
    }

    private class FluentSplashBuilder {
        fun setWindowBGColor(color: Int): FluentSplashBuilder = this
    }

    private class VoidSplashBuilder {
        fun setWindowBGColor(color: Int) = Unit
    }

    private class WrongSplashBuilder {
        fun setWindowBGColor(color: Long): WrongSplashBuilder = this

        fun other(value: Int) = Unit
    }
}
