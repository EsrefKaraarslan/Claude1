package com.elfali.cekim.lines

import com.elfali.cekim.quality.P3
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

enum class LineName(val id: Int, val tr: String, val tag: String, val argb: Long) {
    HEART(1, "Kalp çizgisi", "kalp", 0xFFE53935),
    HEAD(2, "Akıl çizgisi", "akil", 0xFF2E9E44),
    LIFE(3, "Hayat çizgisi", "hayat", 0xFF1E63E9),
    FATE(4, "Kader çizgisi", "kader", 0xFFFF8C00),
}

/**
 * One main line. [points]: in image pixels (of the image the frame was built on), in order along the line.
 * [strength]: network confidence × crease strength along the line (0..1). [lengthMm]: from the hand's own scale.
 * [pieces]: how many separate skeleton pieces were joined (more than one = the line has gaps).
 * [extendedMm]: how much was added at the two ends by following the crease past the network's own ends.
 */
data class PalmLine(
    val name: LineName, val points: List<P3>, val strength: FloatArray, val lengthMm: Float, val pieces: Int,
    val extendedMm: Float = 0f,
) {
    val meanStrength: Float get() = if (strength.isEmpty()) 0f else strength.average().toFloat()
}

/**
 * The photo-resolution canonical crop used to put the lines on the creases themselves: [argb] is
 * (size·[factor])² pixels of the same frame scaled by [factor]; [canonPts] the 21 landmarks in size-grid pixels.
 */
class HiRes(val argb: IntArray, val factor: Int, val canonPts: List<P3>)

/**
 * From the network's maps to named lines (boru.py): threshold, thin, chain the pieces of each name, route between
 * the chain's ends over the photo-resolution crease map, then grow the ends along the crease (stopping at the
 * thumb–index edge, the wrist and the other lines).
 */
object LineExtractor {
    private val ORDER = listOf(LineName.HEART, LineName.HEAD, LineName.LIFE, LineName.FATE)

    /** [p]: line probability, size² (already zero outside the palm region). [q]: name probabilities, 4·size². */
    fun extract(p: FloatArray, q: FloatArray, size: Int, threshold: Float, canonPxPerMm: Float, frame: CanonicalFrame,
                imagePxPerMm: Float, region: BooleanArray? = null, hi: HiRes? = null, minMm: Float = 6f,
                params: Refine.Params = Refine.Params()): List<PalmLine> {
        val n = size * size
        val arg = IntArray(n)
        for (i in 0 until n) {
            var best = 0; var bv = q[i]
            for (c in 1..3) { val v = q[c * n + i]; if (v > bv) { bv = v; best = c } }
            arg[i] = best + 1
        }
        val ends = HashMap<LineName, IntArray>()
        val pieces = HashMap<LineName, Int>()
        for (name in LineName.entries) {
            val m = BooleanArray(n) { p[it] > threshold && arg[it] == name.id }
            val sk = Skeleton.thin(m, size, size)
            val all = Fragments.of(sk, size, size, minPx = 4)
            val ps = all.filter { it.size >= minMm * canonPxPerMm }.sortedByDescending { it.size }
            if (ps.isEmpty()) continue
            val small = all.filter { it.size >= 2.5f * canonPxPerMm && it.size < minMm * canonPxPerMm }
            val (count, e) = chain(ps[0], ps.drop(1) + small, size, canonPxPerMm)
            ends[name] = e; pieces[name] = count
        }
        if (ends.isEmpty()) return emptyList()
        return if (hi == null || region == null) coarse(p, q, size, canonPxPerMm, frame, imagePxPerMm, ends, pieces)
        else fine(p, q, size, canonPxPerMm, frame, imagePxPerMm, region, hi, ends, pieces, params)
    }

    /** Network-resolution routing only (no photo detail available). */
    private fun coarse(p: FloatArray, q: FloatArray, size: Int, canonPxPerMm: Float, frame: CanonicalFrame,
                       imagePxPerMm: Float, ends: Map<LineName, IntArray>, pieces: Map<LineName, Int>): List<PalmLine> {
        val n = size * size
        return ORDER.filter { it in ends }.map { name ->
            val pc = FloatArray(n) { p[it] * q[(name.id - 1) * n + it] }
            val sm = Filters.gaussian(pc, size, size, canonPxPerMm)
            val mx = sm.maxOrNull()?.coerceAtLeast(1e-6f) ?: 1f
            val cost = FloatArray(n) { (1f / (sm[it] / mx + 0.01f)).toDouble().pow(1.5).toFloat() }
            val e = ends.getValue(name)
            val path = PathTracer.route(cost, size, size, e[0], e[1])
            toLine(name, path, size, 1, frame, imagePxPerMm, FloatArray(path.size) { sm[path[it]] / mx }, pieces.getValue(name), 0f)
        }
    }

    private fun fine(p: FloatArray, q: FloatArray, size: Int, canonPxPerMm: Float, frame: CanonicalFrame,
                     imagePxPerMm: Float, region: BooleanArray, hi: HiRes, ends: Map<LineName, IntArray>,
                     pieces: Map<LineName, Int>, params: Refine.Params): List<PalmLine> {
        val f = hi.factor
        val m = size * f
        val nn = m * m
        val pxh = canonPxPerMm * f
        val gray = FloatArray(nn)
        val lab = FloatArray(3)
        for (i in 0 until nn) { val c = hi.argb[i]; LabNorm.lab(c shr 16 and 0xFF, c shr 8 and 0xFF, c and 0xFF, lab); gray[i] = lab[0] }
        val rid = Ridge.map(gray, m, m, pxh)
        val n = size * size
        val paths = LinkedHashMap<LineName, IntArray>()
        val gucs = HashMap<LineName, FloatArray>()
        for (name in ORDER) {
            val e = ends[name] ?: continue
            val pc = FloatArray(n) { p[it] * q[(name.id - 1) * n + it] }
            val ph = Filters.gaussian(Filters.resizeLinear(pc, size, m), m, m, canonPxPerMm * f)
            val mx = (ph.maxOrNull() ?: 0f) + 1e-6f
            val guc = FloatArray(nn) { ph[it] / mx * (0.25f + 0.75f * rid[it]) }
            val cost = FloatArray(nn) { (1.0 / (guc[it] + 0.01).pow(1.5)).toFloat() }
            val a = (e[0] / size) * f * m + (e[0] % size) * f
            val b = (e[1] / size) * f * m + (e[1] % size) * f
            paths[name] = PathTracer.route(cost, m, m, a, b)
            gucs[name] = guc
        }
        val head = paths[LineName.HEAD]; val life = paths[LineName.LIFE]
        if (head != null && life != null) {
            val (h2, l2) = Refine.sharedStart(head, life, m, pxh)
            paths[LineName.HEAD] = h2; paths[LineName.LIFE] = l2
        }
        // Where ends may grow: palm region, on skin (0.8 mm inside its edge), not past the thumb–index edge or the wrist.
        val lmH = hi.canonPts.map { P3(it.x * f, it.y * f) }
        val skin = Filters.erode(SkinMask.of(hi.argb, m, lmH, pxh), m, m, 0.8f * pxh)
        val radial = Refine.Radial(lmH, m)
        val out = Refine.outsideRadial(radial, pxh)
        val wrist = Refine.belowWrist(lmH, m, pxh)
        val regionH = Filters.resizeNearest(region, size, m)
        val grow = BooleanArray(nn) { regionH[it] && skin[it] && !out[it] && !wrist[it] }
        val rs = Filters.gaussian(rid, m, m, 0.4f * pxh)
        val added = HashMap<LineName, Float>()
        for (name in ORDER) {
            var path = paths[name] ?: continue
            val others = BooleanArray(nn)
            for ((o, op) in paths) if (o != name) for (v in op) others[v] = true
            if ((name == LineName.LIFE || name == LineName.FATE) && paths[LineName.HEAD] != null) {
                val hp = paths.getValue(LineName.HEAD)
                val thumbEnd = hp[hp.size - 1] % m > hp[0] % m
                for (v in Refine.virtualContinuation(hp, m, pxh, grow, atEnd = thumbEnd)) others[v] = true
            }
            val forbid = if (others.any { it }) Filters.distance(others, m, m).also { for (i in it.indices) it[i] /= pxh } else null
            var edgeAdd = 0
            if (name == LineName.HEAD) {
                val (np, k) = Refine.extendToEdge(path, rs, grow, radial, pxh, forbid)
                path = np; edgeAdd = k
            }
            val stop = if (name == LineName.LIFE || name == LineName.FATE) 2f else null
            val (np, s0, s1) = Refine.extend(path, rs, grow, m, pxh, forbid, stop, params)
            paths[name] = np
            added[name] = (s0 + s1 + edgeAdd) / pxh
        }
        return ORDER.filter { it in paths }.map { name ->
            val path = paths.getValue(name); val guc = gucs.getValue(name)
            toLine(name, path, m, f, frame, imagePxPerMm, FloatArray(path.size) { guc[path[it]].coerceIn(0f, 1f) },
                pieces.getValue(name), added[name] ?: 0f)
        }
    }

    private fun toLine(name: LineName, path: IntArray, gridW: Int, factor: Int, frame: CanonicalFrame, imagePxPerMm: Float,
                       strength: FloatArray, pieces: Int, extendedMm: Float): PalmLine {
        val pts = smooth(path.map { P3((it % gridW).toFloat() / factor, (it / gridW).toFloat() / factor) }, if (factor > 1) 3 else 5)
            .map { frame.unmap(it.x, it.y) }
        var len = 0f
        for (i in 1 until pts.size) len += hypot(pts[i].x - pts[i - 1].x, pts[i].y - pts[i - 1].y)
        return PalmLine(name, pts, strength, len / imagePxPerMm, pieces, extendedMm)
    }

    /** Outward unit tangent at [end] of a piece: from the centroid of its pixels within [rMm] to the end. */
    private fun endDir(pix: IntArray, end: Int, w: Int, pxPerMm: Float, rMm: Float = 4f): FloatArray {
        val ex = (end % w).toFloat(); val ey = (end / w).toFloat()
        var sx = 0f; var sy = 0f; var c = 0
        val r2 = (rMm * pxPerMm) * (rMm * pxPerMm)
        for (v in pix) {
            val dx = v % w - ex; val dy = v / w - ey
            if (dx * dx + dy * dy < r2) { sx += v % w; sy += v / w; c++ }
        }
        if (c <= 1) { sx = 0f; sy = 0f; for (v in pix) { sx += v % w; sy += v / w }; c = pix.size }
        val vx = ex - sx / c; val vy = ey - sy / c
        val l = sqrt(vx * vx + vy * vy)
        return if (l > 0f) floatArrayOf(vx / l, vy / l) else floatArrayOf(0f, 0f)
    }

    /**
     * From the longest piece, greedily adds pieces that carry the line on from either end (gap ≤ [maxGapMm], same
     * direction within [maxDeg], or an overlapping, side-shifted piece ≤ 4.5 mm away: a classic broken line).
     * Returns the number of pieces used and the two ends of the chain.
     */
    fun chain(main: IntArray, others: List<IntArray>, w: Int, pxPerMm: Float, maxGapMm: Float = 18f,
              maxDeg: Float = 40f): Pair<Int, IntArray> {
        val e = Fragments.farthestPair(main, w)
        val endPts = intArrayOf(e[0], e[1])
        val dirs = arrayOf(endDir(main, e[0], w, pxPerMm), endDir(main, e[1], w, pxPerMm))
        val left = others.toMutableList()
        val cosMax = cos(Math.toRadians(maxDeg.toDouble())).toFloat()
        var used = 1
        while (left.isNotEmpty()) {
            var best = Float.MAX_VALUE; var bu = -1; var bp = -1; var bFar = -1
            for (ui in 0..1) {
                val ux = (endPts[ui] % w).toFloat(); val uy = (endPts[ui] / w).toFloat()
                val tx = dirs[ui][0]; val ty = dirs[ui][1]
                for ((pi, pc) in left.withIndex()) {
                    val pe = Fragments.farthestPair(pc, w)
                    for ((near, far) in listOf(pe[0] to pe[1], pe[1] to pe[0])) {
                        val gx = near % w - ux; val gy = near / w - uy
                        val dist = hypot(gx, gy)
                        if (dist > maxGapMm * pxPerMm) continue
                        val d = endDir(pc, near, w, pxPerMm)
                        val align = -(d[0] * tx + d[1] * ty)              // the piece runs on in the same direction
                        if (align < cosMax) continue
                        val along = gx * tx + gy * ty
                        val side = abs(gx * ty - gy * tx)
                        val stepped = align > 0.9f && side <= 4.5f * pxPerMm && along >= -6f * pxPerMm
                        if (!stepped && dist > 2 * pxPerMm && (gx * tx + gy * ty) / dist < cosMax) continue
                        val score = dist / pxPerMm + 10f * (1f - align)
                        if (score < best) { best = score; bu = ui; bp = pi; bFar = far }
                    }
                }
            }
            if (bu < 0) break
            val pc = left.removeAt(bp)
            used++
            endPts[bu] = bFar
            dirs[bu] = endDir(pc, bFar, w, pxPerMm)
        }
        return used to endPts
    }

    fun smooth(p: List<P3>, k: Int): List<P3> {
        if (p.size < k) return p
        val h = k / 2
        return p.indices.map { i ->
            var sx = 0f; var sy = 0f; var c = 0
            for (j in max(0, i - h)..minOf(p.size - 1, i + h)) { sx += p[j].x; sy += p[j].y; c++ }
            P3(sx / c, sy / c)
        }
    }

    @Deprecated("Use Filters.gaussian", ReplaceWith("Filters.gaussian(src, w, h, sigma)"))
    fun gaussian(src: FloatArray, w: Int, h: Int, sigma: Float): FloatArray = Filters.gaussian(src, w, h, sigma)
}
