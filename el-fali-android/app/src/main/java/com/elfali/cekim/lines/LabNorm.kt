package com.elfali.cekim.lines

import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Network input, the same as ag.py girdi_hazirla(): OpenCV-style 8-bit Lab (sRGB gamma, D65),
 * then per-channel mean/std over the palm mask, and the background damped to a quarter.
 */
object LabNorm {
    private val lin = FloatArray(256) { i ->
        val c = i / 255f
        if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
    }

    private fun f(t: Float) = if (t > 0.008856f) cbrt(t) else 7.787f * t + 16f / 116f

    /** One pixel → (L 0..255, a, b with +128), as OpenCV COLOR_RGB2Lab on 8-bit input (before rounding). */
    fun lab(r: Int, g: Int, b: Int, out: FloatArray, o: Int = 0) {
        val R = lin[r]; val G = lin[g]; val B = lin[b]
        val x = (0.412453f * R + 0.357580f * G + 0.180423f * B) / 0.950456f
        val y = 0.212671f * R + 0.715160f * G + 0.072169f * B
        val z = (0.019334f * R + 0.119193f * G + 0.950227f * B) / 1.088754f
        val fy = f(y)
        val l = if (y > 0.008856f) 116f * fy - 16f else 903.3f * y
        out[o] = l * 255f / 100f
        out[o + 1] = 500f * (f(x) - fy) + 128f
        out[o + 2] = 200f * (fy - f(z)) + 128f
    }

    /**
     * [argb]: size×size pixels (Bitmap.getPixels order). [mask]: palm mask, same layout.
     * Returns CHW float input (3·size·size).
     */
    fun input(argb: IntArray, mask: BooleanArray, size: Int): FloatArray {
        val n = size * size
        val lab = FloatArray(3 * n)
        val px = FloatArray(3)
        for (i in 0 until n) {
            val c = argb[i]
            lab(c shr 16 and 0xFF, c shr 8 and 0xFF, c and 0xFF, px)
            // OpenCV rounds 8-bit results; do the same so statistics match.
            lab[i] = Math.round(px[0]).toFloat().coerceIn(0f, 255f)
            lab[n + i] = Math.round(px[1]).toFloat().coerceIn(0f, 255f)
            lab[2 * n + i] = Math.round(px[2]).toFloat().coerceIn(0f, 255f)
        }
        var count = 0
        for (i in 0 until n) if (mask[i]) count++
        val useAll = count < 100
        for (ch in 0 until 3) {
            val off = ch * n
            var sum = 0.0; var sq = 0.0; var k = 0
            for (i in 0 until n) if (useAll || mask[i]) { val v = lab[off + i].toDouble(); sum += v; sq += v * v; k++ }
            val mean = sum / k
            val sd = sqrt((sq / k - mean * mean).coerceAtLeast(0.0)) + 1.0
            for (i in 0 until n) {
                var v = ((lab[off + i] - mean) / sd).toFloat()
                if (!useAll && !mask[i]) v *= 0.25f
                lab[off + i] = v
            }
        }
        return lab
    }
}
