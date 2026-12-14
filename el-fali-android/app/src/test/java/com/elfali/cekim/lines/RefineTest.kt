package com.elfali.cekim.lines

import com.elfali.cekim.quality.P3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

class RefineTest {
    /** boru.sirt_haritasi(I, px_mm=4) sampled at rows/cols 2, 6, …, 46 for the image of [synthetic]. */
    private val SATO_PY = floatArrayOf(
        0.056f, 0.134f, 0.042f, 0.141f, 0.053f, 0.806f, 0.002f, 0.013f, 0.119f, 0.000f, 0.132f, 0.078f, 0.159f, 0.000f, 0.133f,
        0.000f, 0.000f, 0.588f, 0.473f, 0.126f, 0.000f, 0.199f, 0.000f, 0.092f, 0.047f, 0.106f, 0.076f, 0.144f, 0.133f, 0.128f,
        0.930f, 0.109f, 0.076f, 0.000f, 0.100f, 0.087f, 0.016f, 0.155f, 0.000f, 0.130f, 0.087f, 0.038f, 1.000f, 0.112f, 0.150f,
        0.000f, 0.157f, 0.028f, 0.147f, 0.000f, 0.144f, 0.006f, 0.058f, 0.461f, 0.596f, 0.098f, 0.000f, 0.184f, 0.000f, 0.117f,
        0.061f, 0.070f, 0.107f, 0.133f, 0.033f, 0.852f, 0.076f, 0.078f, 0.035f, 0.015f, 0.063f, 0.111f, 0.003f, 0.168f, 0.000f,
        0.017f, 0.663f, 0.408f, 0.130f, 0.000f, 0.180f, 0.000f, 0.174f, 0.002f, 0.124f, 0.000f, 0.140f, 0.326f, 0.696f, 0.000f,
        0.008f, 0.157f, 0.000f, 0.154f, 0.000f, 0.132f, 0.078f, 0.031f, 0.096f, 0.789f, 0.243f, 0.139f, 0.085f, 0.112f, 0.000f,
        0.062f, 0.023f, 0.129f, 0.000f, 0.168f, 0.111f, 1.000f, 0.003f, 0.000f, 0.125f, 0.000f, 0.194f, 0.000f, 0.182f, 0.000f,
        0.103f, 0.027f, 0.067f, 0.710f, 0.283f, 0.134f, 0.046f, 0.139f, 0.001f, 0.113f, 0.003f, 0.137f, 0.125f, 0.014f, 0.106f,
        0.406f, 0.618f, 0.067f, 0.039f, 0.148f, 0.005f, 0.173f, 0.012f, 0.096f,
    )

    private fun synthetic(): FloatArray = FloatArray(48 * 48) { i ->
        val x = (i % 48).toDouble(); val y = (i / 48).toDouble()
        val c = 20 + 6 * sin(y / 8)
        (150 + 0.3 * x - 0.2 * y + 5 * sin(x * 0.7) * cos(y * 0.5) - 30 * exp(-((x - c) * (x - c)) / (2 * 1.5 * 1.5))).toFloat()
    }

    @Test
    fun satoMatchesPython() {
        val r = Ridge.map(synthetic(), 48, 48, 4f)
        val k = FloatArray(144) { r[(2 + 4 * (it / 12)) * 48 + 2 + 4 * (it % 12)] }
        // Correlation with skimage's result (truncation and the background blur differ slightly).
        val ma = k.average(); val mb = SATO_PY.average()
        var sab = 0.0; var saa = 0.0; var sbb = 0.0
        for (i in k.indices) { val a = k[i] - ma; val b = SATO_PY[i] - mb; sab += a * b; saa += a * a; sbb += b * b }
        val corr = sab / sqrt(saa * sbb)
        assertTrue("correlation $corr", corr > 0.97)
        var maxDiff = 0f
        for (i in k.indices) maxDiff = maxOf(maxDiff, abs(k[i] - SATO_PY[i]))
        assertTrue("max diff $maxDiff", maxDiff < 0.15f)
    }

    @Test
    fun distanceTransformIsExact() {
        val w = 37; val h = 23
        val f = BooleanArray(w * h) { (it * 7919) % 53 == 0 }
        val d = Filters.distance(f, w, h)
        for (i in f.indices) {
            var best = Float.MAX_VALUE
            for (j in f.indices) if (f[j]) best = minOf(best, hypot((i % w - j % w).toFloat(), (i / w - j / w).toFloat()))
            assertEquals(best, d[i], 1e-3f)
        }
    }

    @Test
    fun skinMaskDropsGreyCloth() {
        val n = 120
        // Skin-coloured palm disc on a grey/white checked cloth.
        val argb = IntArray(n * n) { i ->
            val x = i % n; val y = i / n
            if (hypot(x - 60f, y - 60f) < 40f) (0xFF shl 24) or (215 shl 16) or (170 shl 8) or 150
            else if ((x / 6 + y / 6) % 2 == 0) 0xFF8A8A8A.toInt() else 0xFFF2F2F2.toInt()
        }
        val pts = MutableList(21) { P3(60f, 60f) }
        pts[0] = P3(60f, 95f); pts[1] = P3(85f, 85f); pts[5] = P3(85f, 30f); pts[9] = P3(62f, 25f)
        pts[13] = P3(45f, 28f); pts[17] = P3(30f, 35f)
        val m = SkinMask.of(argb, n, pts, 1f)
        var wrong = 0
        for (i in m.indices) if (m[i] != (hypot(i % n - 60f, i / n - 60f) < 40f)) wrong++
        assertTrue("wrong $wrong", wrong < n * n / 100)
    }

    /** A straight dark crease from (20, 50) to (100, 50) on a 120² grid; the path covers only x = 40..70. */
    @Test
    fun extendFollowsTheCreaseAndStopsAtItsEnd() {
        val n = 120
        val rs = FloatArray(n * n) { i -> val x = i % n; val y = i / n; if (x in 20..100) exp(-((y - 50) * (y - 50)) / 4f) else 0.02f }
        val path = IntArray(31) { 50 * n + 40 + it }
        val region = BooleanArray(n * n) { true }
        val (out, a, b) = Refine.extend(path, rs, region, n, 2f, null, null)
        val xs = out.map { it % n }
        assertTrue("start ${xs.first()}", abs(xs.first() - 20) <= 2)
        assertTrue("end ${xs.last()}", abs(xs.last() - 100) <= 2)
        assertTrue(a > 0f && b > 0f)
        assertTrue(out.all { abs(it / n - 50) <= 1 })
    }

    @Test
    fun extendStopsNextToAnotherLine() {
        val n = 120
        val rs = FloatArray(n * n) { i -> val y = i / n; exp(-((y - 50) * (y - 50)) / 4f) }
        val path = IntArray(31) { 50 * n + 40 + it }
        val other = BooleanArray(n * n) { it % n == 90 }                       // a vertical line at x = 90
        val forbid = Filters.distance(other, n, n).also { for (i in it.indices) it[i] /= 2f }
        val (out, _, _) = Refine.extend(path, rs, BooleanArray(n * n) { true }, n, 2f, forbid, 2f)
        val last = out.last() % n
        assertTrue("last $last", last in 84..88)
    }

    @Test
    fun chainJoinsSteppedBrokenLine() {
        val w = 100
        val a = IntArray(40) { (10 + it) * w + 30 }                    // vertical piece x = 30, y 10..49
        val b = IntArray(30) { (47 + it) * w + 36 }                    // overlaps by 3 px, shifted 6 px sideways
        val c = IntArray(20) { 20 * w + 60 + it }                      // unrelated horizontal piece
        val (count, ends) = LineExtractor.chain(a, listOf(b, c), w, 2f)
        assertEquals(2, count)
        val ys = ends.map { it / w }.sorted()
        assertEquals(10, ys[0]); assertEquals(76, ys[1])
    }

    @Test
    fun headReachesTheThumbIndexEdge() {
        val n = 200
        // Landmarks: thumb MCP (2) at (180, 160), index MCP (5) at (150, 40): the edge runs on the right.
        val lm = MutableList(21) { P3(100f, 100f) }
        lm[0] = P3(100f, 190f); lm[2] = P3(180f, 160f); lm[5] = P3(150f, 40f); lm[9] = P3(110f, 35f)
        lm[13] = P3(75f, 40f); lm[17] = P3(45f, 50f)
        val radial = Refine.Radial(lm, n)
        val rs = FloatArray(n * n) { i -> val y = i / n; exp(-((y - 100) * (y - 100)) / 4f) }   // crease y = 100
        val path = IntArray(80) { 100 * n + 40 + it }                                            // ends at x = 119
        val (out, k) = Refine.extendToEdge(path, rs, BooleanArray(n * n) { true }, radial, 2f, null)
        assertTrue(k > 0)
        val end = out.last()
        assertTrue("edge out ${radial.out[end]}", radial.out[end] > -1.5f * 2f - 1f)
        assertTrue(abs(end / n - 100) <= 1)
    }
}
