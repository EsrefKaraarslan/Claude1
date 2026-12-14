package com.elfali.cekim.lines

import com.elfali.cekim.quality.P3
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * The palm region in the canonical crop (bolge.py avuc_maskesi): convex hull of wrist, thumb base, thumb MCP and
 * the four finger knuckles, grown by [marginMm], minus white/grey background (low saturation and bright).
 */
object PalmMask {
    val PALM = intArrayOf(0, 1, 2, 5, 9, 13, 17)

    fun hull(pts: List<P3>): List<P3> {
        val s = pts.sortedWith(compareBy({ it.x }, { it.y }))
        fun cross(o: P3, a: P3, b: P3) = (a.x - o.x) * (b.y - o.y) - (a.y - o.y) * (b.x - o.x)
        val lower = ArrayList<P3>(); val upper = ArrayList<P3>()
        for (p in s) { while (lower.size >= 2 && cross(lower[lower.size - 2], lower.last(), p) <= 0) lower.removeAt(lower.size - 1); lower.add(p) }
        for (p in s.reversed()) { while (upper.size >= 2 && cross(upper[upper.size - 2], upper.last(), p) <= 0) upper.removeAt(upper.size - 1); upper.add(p) }
        return lower.dropLast(1) + upper.dropLast(1)
    }

    private fun segDist2(px: Float, py: Float, a: P3, b: P3): Float {
        val dx = b.x - a.x; val dy = b.y - a.y
        val l2 = dx * dx + dy * dy
        val t = if (l2 <= 0f) 0f else (((px - a.x) * dx + (py - a.y) * dy) / l2).coerceIn(0f, 1f)
        val qx = a.x + t * dx - px; val qy = a.y + t * dy - py
        return qx * qx + qy * qy
    }

    private fun inside(px: Float, py: Float, poly: List<P3>): Boolean {
        var c = false
        var j = poly.size - 1
        for (i in poly.indices) {
            val a = poly[i]; val b = poly[j]
            if ((a.y > py) != (b.y > py) && px < (b.x - a.x) * (py - a.y) / (b.y - a.y) + a.x) c = !c
            j = i
        }
        return c
    }

    /** [canonPts]: the 21 landmarks in canonical pixels. [argb]: canonical crop (null = skip the skin test). */
    fun mask(canonPts: List<P3>, size: Int, pxPerMm: Float, marginMm: Float, argb: IntArray?): BooleanArray {
        val h = hull(PALM.map { canonPts[it] })
        val r = max(1, (marginMm * pxPerMm).roundToInt()).toFloat()
        val r2 = r * r
        val out = BooleanArray(size * size)
        val x0 = max(0, (h.minOf { it.x } - r - 1).toInt()); val x1 = min(size - 1, (h.maxOf { it.x } + r + 1).toInt())
        val y0 = max(0, (h.minOf { it.y } - r - 1).toInt()); val y1 = min(size - 1, (h.maxOf { it.y } + r + 1).toInt())
        for (y in y0..y1) for (x in x0..x1) {
            val fx = x.toFloat(); val fy = y.toFloat()
            var ok = inside(fx, fy, h)
            if (!ok) {
                var j = h.size - 1
                for (i in h.indices) { if (segDist2(fx, fy, h[j], h[i]) <= r2) { ok = true; break }; j = i }
            }
            if (ok && argb != null) {
                val c = argb[y * size + x]
                val R = c shr 16 and 0xFF; val G = c shr 8 and 0xFF; val B = c and 0xFF
                val v = max(R, max(G, B)); val mn = min(R, min(G, B))
                val s = if (v == 0) 0 else (255 * (v - mn) + v / 2) / v
                if (s < 25 && v > 200) ok = false
            }
            out[y * size + x] = ok
        }
        return out
    }

    /** Pixels inside the convex polygon [poly] and at least [r] pixels from its edges. */
    fun inset(poly: List<P3>, size: Int, r: Float): BooleanArray {
        val out = BooleanArray(size * size)
        val r2 = r * r
        val x0 = max(0, poly.minOf { it.x }.toInt()); val x1 = min(size - 1, poly.maxOf { it.x }.toInt() + 1)
        val y0 = max(0, poly.minOf { it.y }.toInt()); val y1 = min(size - 1, poly.maxOf { it.y }.toInt() + 1)
        for (y in y0..y1) for (x in x0..x1) {
            val fx = x.toFloat(); val fy = y.toFloat()
            if (!inside(fx, fy, poly)) continue
            var ok = true
            var j = poly.size - 1
            for (i in poly.indices) { if (segDist2(fx, fy, poly[j], poly[i]) < r2) { ok = false; break }; j = i }
            out[y * size + x] = ok
        }
        return out
    }

    @Suppress("unused")
    fun area(m: BooleanArray) = m.count { it }.toFloat() / m.size
}

internal fun sqr(v: Float) = v * v
internal fun dist(ax: Float, ay: Float, bx: Float, by: Float) = sqrt(sqr(ax - bx) + sqr(ay - by))
