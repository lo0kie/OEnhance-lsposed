package com.lookie.oenhance.inject

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

internal object DarkSplashColorPolicy {
    private const val OPAQUE = 0xFF000000.toInt()
    private const val MIN_ALPHA = 32
    private const val LIGHT_LUMINANCE_THRESHOLD = 0.18f
    private const val MAX_DARK_LIGHTNESS = 0.22f
    private const val FALLBACK_DARK = 0xFF111318.toInt()
    private const val INVERT_FOREGROUND = 0xFFF2F2F2.toInt()
    private const val INVERT_CHROMA_GAIN = 1.15f

    fun darken(color: Int): Int? {
        if (alpha(color) <= MIN_ALPHA) return null
        if (relativeLuminance(color) <= LIGHT_LUMINANCE_THRESHOLD) return null
        return deriveDarkColor(color) or OPAQUE
    }

    fun relativeLuminance(color: Int): Float =
        0.2126f * linearize(red(color) / 255f) +
            0.7152f * linearize(green(color) / 255f) +
            0.0722f * linearize(blue(color) / 255f)

    fun darkInvertMatrix(
        darkColor: Int = FALLBACK_DARK,
    ): FloatArray {
        val darkChannels =
            floatArrayOf(
                red(darkColor) / 255f,
                green(darkColor) / 255f,
                blue(darkColor) / 255f,
            )
        val lightChannels =
            floatArrayOf(
                red(INVERT_FOREGROUND) / 255f,
                green(INVERT_FOREGROUND) / 255f,
                blue(INVERT_FOREGROUND) / 255f,
            )
        val luminanceWeights = floatArrayOf(0.2126f, 0.7152f, 0.0722f)
        val values = ArrayList<Float>(20)
        repeat(3) { row ->
            val light = lightChannels[row]
            val swing = light - darkChannels[row]
            val chromaWeight = swing + INVERT_CHROMA_GAIN
            repeat(3) { column ->
                val identity = if (row == column) INVERT_CHROMA_GAIN else 0f
                values += identity - chromaWeight * luminanceWeights[column]
            }
            values += 0f
            values += light * 255f
        }
        values += listOf(0f, 0f, 0f, 1f, 0f)
        return values.toFloatArray()
    }

    fun applyToneMatrix(
        matrix: FloatArray,
        color: Int,
    ): Int {
        require(matrix.size == 20) { "颜色矩阵必须包含 20 个值" }
        val channels =
            floatArrayOf(
                red(color).toFloat(),
                green(color).toFloat(),
                blue(color).toFloat(),
                alpha(color).toFloat(),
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

    private fun deriveDarkColor(sourceColor: Int): Int {
        val red = red(sourceColor) / 255f
        val green = green(sourceColor) / 255f
        val blue = blue(sourceColor) / 255f
        val maximum = max(red, max(green, blue))
        val minimum = min(red, min(green, blue))
        val chroma = maximum - minimum
        if (chroma < 0.04f) return FALLBACK_DARK

        val lightness = (maximum + minimum) / 2f
        val saturation =
            if (lightness > 0.5f) {
                chroma / (2f - maximum - minimum)
            } else {
                chroma / (maximum + minimum)
            }
        val hue =
            when (maximum) {
                red -> ((green - blue) / chroma + if (green < blue) 6f else 0f) / 6f
                green -> ((blue - red) / chroma + 2f) / 6f
                else -> ((red - green) / chroma + 4f) / 6f
            }
        return hslToColor(
            hue = hue,
            saturation = (saturation * 0.68f).coerceIn(0f, 0.72f),
            lightness = (lightness * 0.22f).coerceIn(0.05f, MAX_DARK_LIGHTNESS),
        )
    }

    private fun hslToColor(
        hue: Float,
        saturation: Float,
        lightness: Float,
    ): Int {
        val chroma = (1f - abs(2f * lightness - 1f)) * saturation
        val segment = (hue * 6f) % 6f
        val intermediate = chroma * (1f - abs(segment % 2f - 1f))
        val (redPrime, greenPrime, bluePrime) =
            when (segment.toInt().coerceIn(0, 5)) {
                0 -> Triple(chroma, intermediate, 0f)
                1 -> Triple(intermediate, chroma, 0f)
                2 -> Triple(0f, chroma, intermediate)
                3 -> Triple(0f, intermediate, chroma)
                4 -> Triple(intermediate, 0f, chroma)
                else -> Triple(chroma, 0f, intermediate)
            }
        val match = lightness - chroma / 2f
        val red = ((redPrime + match) * 255f).toInt().coerceIn(0, 255)
        val green = ((greenPrime + match) * 255f).toInt().coerceIn(0, 255)
        val blue = ((bluePrime + match) * 255f).toInt().coerceIn(0, 255)
        return (red shl 16) or (green shl 8) or blue
    }

    private fun linearize(channel: Float): Float =
        if (channel <= 0.04045f) {
            channel / 12.92f
        } else {
            ((channel + 0.055f) / 1.055f).pow(2.4f)
        }

    private fun alpha(color: Int): Int = color ushr 24 and 0xFF

    private fun red(color: Int): Int = color ushr 16 and 0xFF

    private fun green(color: Int): Int = color ushr 8 and 0xFF

    private fun blue(color: Int): Int = color and 0xFF
}
