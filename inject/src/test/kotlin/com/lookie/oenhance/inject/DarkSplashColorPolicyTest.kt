package com.lookie.oenhance.inject

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DarkSplashColorPolicyTest {
    @Test
    fun `light window colors become opaque dark colors`() {
        val white = DarkSplashColorPolicy.darken(0xFFFFFFFF.toInt())
        val blue = DarkSplashColorPolicy.darken(0xFF4C8DFF.toInt())

        assertNotNull(white)
        assertNotNull(blue)
        assertTrue(DarkSplashColorPolicy.relativeLuminance(white!!) < 0.18f)
        assertTrue(DarkSplashColorPolicy.relativeLuminance(blue!!) < 0.18f)
        assertEquals(0xFF, white ushr 24)
        assertNotEquals(white, blue)
    }

    @Test
    fun `already dark and transparent colors stay untouched`() {
        assertNull(DarkSplashColorPolicy.darken(0xFF101010.toInt()))
        assertNull(DarkSplashColorPolicy.darken(0x20FFFFFF))
    }

    @Test
    fun `tone matrix inverts light and dark while preserving alpha`() {
        val matrix = DarkSplashColorPolicy.darkInvertMatrix()
        val white = applyToneMatrix(matrix, 0xFFFFFFFF.toInt())
        val black = applyToneMatrix(matrix, 0xFF000000.toInt())
        val translucent = applyToneMatrix(matrix, 0x80FFFFFF.toInt())

        assertTrue(DarkSplashColorPolicy.relativeLuminance(white) < 0.02f)
        assertEquals(0xFFF2F2F2.toInt(), black)
        assertEquals(0x80, translucent ushr 24)
        assertNotEquals(white, black)
    }

    private fun applyToneMatrix(
        matrix: FloatArray,
        color: Int,
    ): Int {
        require(matrix.size == 20)
        val channels =
            floatArrayOf(
                ((color ushr 16) and 0xFF).toFloat(),
                ((color ushr 8) and 0xFF).toFloat(),
                (color and 0xFF).toFloat(),
                ((color ushr 24) and 0xFF).toFloat(),
            )
        val output = IntArray(4)
        repeat(4) { row ->
            var value = matrix[row * 5 + 4]
            repeat(4) { column ->
                value += matrix[row * 5 + column] * channels[column]
            }
            output[row] = value.toInt().coerceIn(0, 255)
        }
        return (output[3] shl 24) or
            (output[0] shl 16) or
            (output[1] shl 8) or
            output[2]
    }
}
