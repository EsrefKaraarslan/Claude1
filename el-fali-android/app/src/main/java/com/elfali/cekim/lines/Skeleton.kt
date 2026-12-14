package com.elfali.cekim.lines

import java.util.ArrayDeque

/** Binary image helpers on row-major BooleanArray grids. */
object Skeleton {
    // Neighbour offsets in Zhang–Suen order: P2 (N), P3 (NE), P4 (E), P5 (SE), P6 (S), P7 (SW), P8 (W), P9 (NW).
    private val DX = intArrayOf(0, 1, 1, 1, 0, -1, -1, -1)
    private val DY = intArrayOf(-1, -1, 0, 1, 1, 1, 0, -1)

    /** Zhang–Suen thinning to an 8-connected one-pixel skeleton. */
    fun thin(src: BooleanArray, w: Int, h: Int): BooleanArray {
        val m = src.copyOf()
        val del = ArrayList<Int>()
        val p = BooleanArray(8)
        var changed = true
        while (changed) {
            changed = false
            for (pass in 0..1) {
                del.clear()
                for (y in 1 until h - 1) for (x in 1 until w - 1) {
                    val i = y * w + x
                    if (!m[i]) continue
                    var b = 0
                    for (k in 0..7) { p[k] = m[(y + DY[k]) * w + x + DX[k]]; if (p[k]) b++ }
                    if (b < 2 || b > 6) continue
                    var a = 0
                    for (k in 0..7) if (!p[k] && p[(k + 1) % 8]) a++
                    if (a != 1) continue
                    if (pass == 0) {
                        if (p[0] && p[2] && p[4]) continue
                        if (p[2] && p[4] && p[6]) continue
                    } else {
                        if (p[0] && p[2] && p[6]) continue
                        if (p[0] && p[4] && p[6]) continue
                    }
                    del.add(i)
                }
                if (del.isNotEmpty()) { changed = true; for (i in del) m[i] = false }
            }
        }
        pruneStairs(m, w, h)
        return m
    }

    /**
     * Zhang–Suen leaves "staircase" pixels on diagonal runs; each has three skeleton neighbours and would count as a
     * junction. A pixel with ≥ 3 neighbours that all hang together (one 8-connected group without it) is redundant
     * and removed, one at a time so connectivity is kept (skimage's skeleton has no such pixels either).
     */
    private fun pruneStairs(m: BooleanArray, w: Int, h: Int) {
        val nx = IntArray(8); val ny = IntArray(8)
        var changed = true
        var rounds = 0
        while (changed && rounds++ < 4) {
            changed = false
            for (y in 1 until h - 1) for (x in 1 until w - 1) {
                val i = y * w + x
                if (!m[i]) continue
                var k = 0
                for (d in 0..7) if (m[(y + DY[d]) * w + x + DX[d]]) { nx[k] = DX[d]; ny[k] = DY[d]; k++ }
                if (k < 3) continue
                // count 8-connected groups among the neighbours (adjacent if Chebyshev distance 1)
                val seen = BooleanArray(k)
                var groups = 0
                for (a in 0 until k) {
                    if (seen[a]) continue
                    groups++
                    val st = ArrayList<Int>(); st.add(a); seen[a] = true
                    while (st.isNotEmpty()) {
                        val c = st.removeAt(st.size - 1)
                        for (b in 0 until k) if (!seen[b] && kotlin.math.abs(nx[b] - nx[c]) <= 1 && kotlin.math.abs(ny[b] - ny[c]) <= 1) {
                            seen[b] = true; st.add(b)
                        }
                    }
                }
                if (groups == 1) { m[i] = false; changed = true }
            }
        }
    }

    fun neighbours8(i: Int, w: Int, h: Int, out: IntArray): Int {
        val x = i % w; val y = i / w; var n = 0
        for (k in 0..7) {
            val xx = x + DX[k]; val yy = y + DY[k]
            if (xx in 0 until w && yy in 0 until h) out[n++] = yy * w + xx
        }
        return n
    }

    /** 8-connected component labels (0 = background). Returns the number of components. */
    fun label(m: BooleanArray, w: Int, h: Int, out: IntArray): Int {
        out.fill(0)
        var n = 0
        val q = ArrayDeque<Int>()
        val nb = IntArray(8)
        for (i in m.indices) {
            if (!m[i] || out[i] != 0) continue
            n++; out[i] = n; q.add(i)
            while (q.isNotEmpty()) {
                val c = q.poll()
                val k = neighbours8(c, w, h, nb)
                for (j in 0 until k) { val t = nb[j]; if (m[t] && out[t] == 0) { out[t] = n; q.add(t) } }
            }
        }
        return n
    }

    fun dilate3(m: BooleanArray, w: Int, h: Int): BooleanArray {
        val o = BooleanArray(m.size)
        val nb = IntArray(8)
        for (i in m.indices) if (m[i]) {
            o[i] = true
            val k = neighbours8(i, w, h, nb)
            for (j in 0 until k) o[nb[j]] = true
        }
        return o
    }
}
