package com.lookie.oenhance.inject

import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class MethodParameterLayoutsTest {
    @Test
    fun `method parameter layout is cached and marks the first string`() {
        val method = Samples::class.java.getDeclaredMethod("target", Int::class.javaPrimitiveType, String::class.java)

        val first = MethodParameterLayouts.get(method)
        val second = MethodParameterLayouts.get(method)

        assertSame(first, second)
        assertTrue(first[1].firstString)
    }

    private class Samples {
        @Suppress("UNUSED_PARAMETER")
        fun target(
            count: Int,
            value: String,
        ) {}
    }
}
