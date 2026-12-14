package com.elfali.cekim.lines

import com.elfali.cekim.quality.P3
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

/**
 * Skin learnt from the palm's own colour (bolge.py ten_maskesi): Lab a*, b* median and MAD inside the palm
 * (knuckle hull shrunk by 3 mm); a pixel is skin when its colour distance is under [k] MADs and it is not very
 * dark. Creases leave holes, so the mask is closed, holes are filled, and only parts touching the palm are kept.
 * Separates patterned or grey cloth and white sheets that the plain saturation test lets through.
 */
object SkinMask {
    private val INNER = intArrayOf(0, 1, 5, 9, 13, 17)

    fun of(argb: IntArray, size: Int, pts: List<P3>, pxPerMm: Float, k: Float = 4f, closeMm: Float = 2f): BooleanArray {
        val n = size * size
        val hull = PalmMask.hull(INNER.map { pts[it] })
        var inner = PalmMask.inset(hull, size, 3f * pxPerMm)   // Python: 6 mm square erosion = 3 mm per side
        if (inner.count { it } <= 50) inner = PalmMask.inset(hull, size, 0f)
        val L = IntArray(n); val A = IntArray(n); val B = IntArray(n)
        val px = FloatArray(3)
        val ha = IntArray(256); val hb = IntArray(256); val hl = IntArray(256)
        var cnt = 0
        for (i in 0 until n) {
            val c = argb[i]
            LabNorm.lab(c shr 16 and 0xFF, c shr 8 and 0xFF, c and 0xFF, px)
            L[i] = Math.round(px[0]).coerceIn(0, 255); A[i] = Math.round(px[1]).coerceIn(0, 255); B[i] = Math.round(px[2]).coerceIn(0, 255)
            if (inner[i]) { ha[A[i]]++; hb[B[i]]++; hl[L[i]]++; cnt++ }
        }
        if (cnt < 50) return BooleanArray(n) { true }
        val ma = median(ha, cnt); val mb = median(hb, cnt); val ml = median(hl, cnt)
        val da = IntArray(256); val db = IntArray(256)
        for (v in 0..255) { da[abs(v - ma.toInt()).coerceIn(0, 255)] += ha[v]; db[abs(v - mb.toInt()).coerceIn(0, 255)] += hb[v] }
        val sa = max(1.5f, median(da, cnt) * 1.4826f); val sb = max(1.5f, median(db, cnt) * 1.4826f)
        val m = BooleanArray(n) { i ->
            hypot((A[i] - ma) / sa, (B[i] - mb) / sb) < k && L[i] > 0.35f * ml
        }
        val r = max(1.5f, closeMm * pxPerMm / 2f)
        var c = Filters.erode(Filters.dilate(m, size, size, r), size, size, r)
        c = Filters.fillHoles(c, size, size)
        val lab = IntArray(n)
        val nc = Skeleton.label(c, size, size, lab)
        if (nc > 1) {
            val keep = BooleanArray(nc + 1)
            for (i in 0 until n) if (inner[i] && c[i]) keep[lab[i]] = true
            if (keep.any { it }) for (i in 0 until n) c[i] = c[i] && keep[lab[i]]
        }
        return c
    }

    /** Median of a 256-bin histogram holding [count] values (lower median, as numpy for even counts ±0.5). */
    private fun median(h: IntArray, count: Int): Float {
        val half = count / 2
        var acc = 0
        var lo = -1
        for (v in 0..255) {
            acc += h[v]
            if (lo < 0 && acc > (count - 1) / 2) lo = v
            if (acc > half) return if (count % 2 == 1) v.toFloat() else 0.5f * (lo + v)
        }
        return 0f
    }
}
