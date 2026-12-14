package com.elfali.cekim.lines

import com.elfali.cekim.quality.P3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.roundToInt

class LinesTest {
    /** r, g, b, then OpenCV 8-bit COLOR_RGB2Lab output (L, a, b). */
    private val LAB_FIXTURE = arrayOf(
        intArrayOf(0, 0, 0, 0, 128, 128),
        intArrayOf(255, 255, 255, 255, 128, 128),
        intArrayOf(200, 150, 120, 169, 143, 151),
        intArrayOf(10, 5, 3, 5, 128, 130),
        intArrayOf(233, 1, 127, 129, 208, 126),
        intArrayOf(210, 33, 204, 130, 208, 80),
        intArrayOf(30, 119, 209, 126, 136, 75),
        intArrayOf(77, 87, 71, 91, 121, 136),
        intArrayOf(184, 65, 253, 135, 203, 56),
        intArrayOf(113, 122, 129, 129, 126, 123),
        intArrayOf(149, 141, 130, 151, 129, 135),
        intArrayOf(254, 206, 202, 221, 144, 136),
        intArrayOf(179, 159, 87, 168, 126, 168),
        intArrayOf(253, 119, 55, 167, 175, 185),
        intArrayOf(216, 41, 219, 136, 210, 76),
        intArrayOf(156, 29, 11, 87, 178, 171),
        intArrayOf(113, 9, 36, 59, 171, 143),
        intArrayOf(131, 248, 119, 226, 71, 179),
        intArrayOf(206, 234, 210, 230, 114, 137),
        intArrayOf(161, 112, 131, 135, 150, 125),
        intArrayOf(68, 127, 97, 124, 101, 138),
        intArrayOf(63, 254, 3, 224, 47, 211),
        intArrayOf(24, 49, 248, 93, 192, 31),
        intArrayOf(177, 225, 51, 214, 90, 201),
    )

    @Test
    fun labMatchesOpenCvWithinOne() {
        val o = FloatArray(3)
        for (r in LAB_FIXTURE) {
            LabNorm.lab(r[0], r[1], r[2], o)
            for (k in 0..2) assertTrue("rgb ${r.take(3)} ch $k ${o[k]} vs ${r[3 + k]}", abs(o[k].roundToInt() - r[3 + k]) <= 1)
        }
    }

    private fun hand(): List<P3> {
        val p = MutableList(21) { P3(500f, 600f) }
        p[0] = P3(400f, 900f); p[9] = P3(520f, 420f); p[5] = P3(650f, 470f); p[17] = P3(330f, 520f)
        return p
    }

    @Test
    fun canonicalFrameMatchesPython() {
        val f = CanonicalFrame.of(hand(), 384)
        val py = floatArrayOf(0.485769f, 0.121442f, -111.605313f, -0.121442f, 0.485769f, -72.743833f)
        assertFalse(f.mirrored)
        for (i in 0..5) assertEquals(py[i], f.a[i], 1e-3f)
        val w = f.map(400f, 900f)
        assertEquals(192f, w.x, 1e-3f)
        val back = f.unmap(w.x, w.y)
        assertEquals(400f, back.x, 1e-2f); assertEquals(900f, back.y, 1e-2f)
    }

    @Test
    fun mirroredHandPutsThumbSideRight() {
        val m = hand().map { P3(1000f - it.x, it.y) }      // mirror image: a left palm
        val f = CanonicalFrame.of(m, 384)
        assertTrue(f.mirrored)
        // index MCP must land on the right of the centre line in both cases
        assertTrue(CanonicalFrame.of(hand(), 384).map(650f, 470f).x > 192f)
        assertTrue(f.map(350f, 470f).x > 192f)
    }

    private fun drawLine(m: BooleanArray, w: Int, x0: Int, y0: Int, x1: Int, y1: Int, thick: Int) {
        val n = maxOf(abs(x1 - x0), abs(y1 - y0))
        for (s in 0..n) {
            val x = x0 + (x1 - x0) * s / n; val y = y0 + (y1 - y0) * s / n
            for (dy in -thick..thick) for (dx in -thick..thick) {
                val xx = x + dx; val yy = y + dy
                if (xx in 0 until w && yy in 0 until w) m[yy * w + xx] = true
            }
        }
    }

    @Test
    fun thinningGivesOnePixelLine() {
        val w = 120
        val m = BooleanArray(w * w)
        drawLine(m, w, 10, 60, 110, 60, 3)
        val s = Skeleton.thin(m, w, w)
        val cols = (0 until w).map { x -> (0 until w).count { y -> s[y * w + x] } }
        assertTrue(cols.subList(20, 100).all { it == 1 })
    }

    @Test
    fun crossingLinesStayTwoPieces() {
        val w = 200
        val m = BooleanArray(w * w)
        drawLine(m, w, 20, 20, 180, 180, 1)
        drawLine(m, w, 20, 180, 180, 20, 1)
        val f = Fragments.of(Skeleton.thin(m, w, w), w, w, minPx = 10)
        assertEquals(2, f.size)
        f.forEach { assertTrue(it.size > 130) }
    }

    @Test
    fun routeFollowsCheapValley() {
        val w = 50; val h = 30
        val cost = FloatArray(w * h) { 100f }
        for (x in 0 until w) cost[20 * w + x] = 1f          // a cheap row at y = 20
        val p = PathTracer.route(cost, w, h, 20 * w + 2, 20 * w + 47)
        assertTrue(p.all { it / w == 20 })
        assertEquals(46, p.size)
    }

    @Test
    fun extractorFindsSyntheticHeartLine() {
        val size = 96
        val n = size * size
        val p = FloatArray(n); val q = FloatArray(4 * n) { 0.05f }
        for (x in 10..85) { val y = 30 + (x - 10) / 8; p[y * size + x] = 0.95f; p[(y + 1) * size + x] = 0.9f; q[y * size + x] = 0.9f; q[(y + 1) * size + x] = 0.9f }
        val frame = CanonicalFrame(floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f), false, 100f, size)
        val lines = LineExtractor.extract(p, q, size, 0.5f, 1f, frame, imagePxPerMm = 1f, minMm = 6f)
        assertEquals(1, lines.size)
        val l = lines[0]
        assertEquals(LineName.HEART, l.name)
        assertTrue("length ${l.lengthMm}", l.lengthMm in 65f..85f)
    }

    @Test
    fun palmMaskCoversHullAndMargin() {
        val pts = MutableList(21) { P3(50f, 50f) }
        val ring = listOf(0 to P3(50f, 80f), 1 to P3(70f, 70f), 2 to P3(80f, 50f), 5 to P3(65f, 25f), 9 to P3(50f, 22f), 13 to P3(38f, 25f), 17 to P3(25f, 35f))
        ring.forEach { (i, p) -> pts[i] = p }
        val m = PalmMask.mask(pts, 100, pxPerMm = 1f, marginMm = 5f, argb = null)
        assertTrue(m[50 * 100 + 50])            // centre
        assertTrue(m[84 * 100 + 50])            // 4 px below the wrist point: inside the margin
        assertFalse(m[95 * 100 + 50])           // 15 px below: outside
    }
}
