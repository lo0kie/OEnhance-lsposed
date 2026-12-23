package com.lookie.oenhance.inject

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import java.util.Collections
import java.util.WeakHashMap

internal object SplashSurfaceDarkener {
    private const val SAMPLE_SIZE = 16
    private const val MIN_LIGHT_LUMINANCE = 0.5f
    private val rewritten =
        Collections.synchronizedMap(WeakHashMap<Drawable, Boolean>())

    fun darken(drawable: Drawable): Drawable? {
        if (rewritten.containsKey(drawable)) return null
        if (drawable is ColorDrawable) {
            val dark = DarkSplashColorPolicy.darken(drawable.color) ?: return null
            return ColorDrawable(dark).also(::markRewritten)
        }

        val clone =
            runCatching {
                    drawable.constantState?.newDrawable()?.mutate()
                }
                .getOrNull() ?: return null
        if (!isMostlyLight(clone)) return null
        val matrix = ColorMatrix(DarkSplashColorPolicy.darkInvertMatrix())
        clone.colorFilter = ColorMatrixColorFilter(matrix)
        return clone.also(::markRewritten)
    }

    private fun isMostlyLight(drawable: Drawable): Boolean {
        val bitmap =
            runCatching {
                    Bitmap.createBitmap(
                        SAMPLE_SIZE,
                        SAMPLE_SIZE,
                        Bitmap.Config.ARGB_8888,
                    )
                }
                .getOrNull() ?: return false
        return try {
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, SAMPLE_SIZE, SAMPLE_SIZE)
            drawable.draw(canvas)
            val pixels = IntArray(SAMPLE_SIZE * SAMPLE_SIZE)
            bitmap.getPixels(
                pixels,
                0,
                SAMPLE_SIZE,
                0,
                0,
                SAMPLE_SIZE,
                SAMPLE_SIZE,
            )
            var weight = 0f
            var luminance = 0f
            pixels.forEach { pixel ->
                val alpha = (pixel ushr 24 and 0xFF) / 255f
                if (alpha > 0.125f) {
                    weight += alpha
                    luminance += DarkSplashColorPolicy.relativeLuminance(pixel) * alpha
                }
            }
            weight > 0f && luminance / weight >= MIN_LIGHT_LUMINANCE
        } catch (_: Throwable) {
            false
        } finally {
            bitmap.recycle()
        }
    }

    private fun markRewritten(drawable: Drawable) {
        rewritten[drawable] = true
    }
}
