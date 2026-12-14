package com.elfali.cekim.lines

import com.elfali.cekim.quality.P3
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Line-end rules on the photo-resolution canonical grid (boru.py uzat, kenara_uzat, radyal_kenar_disi,
 * bilek_alti, _sanal_devam, ortak_baslangic). Paths are pixel indices (row-major) on an n×n grid, ordered
 * along the line. In the canonical frame the thumb is on the right (large x) and the fingers are up (small y).
 */
object Refine {
    const val RADIAL_MARGIN_MM = 6f
    const val WRIST_MARGIN_MM = 4f

    class Params(
        val thresholdRatio: Float = 0.5f, val maxTurnDeg: Float = 28f, val maxMm: Float = 45f, val backMm: Float = 3f,
        val gapMm: Float = 4f, val totalTurnDeg: Float = 40f,
    )

    /** Position along the thumb-MCP → index-MCP line (t, 0..1) and distance outwards from it (pixels). */
    class Radial(lm: List<P3>, val n: Int) {
        val t = FloatArray(n * n); val out = FloatArray(n * n)
        init {
            val p2 = lm[2]; val p5 = lm[5]
            val mx = (lm[0].x + lm[5].x + lm[9].x + lm[13].x + lm[17].x) / 5f
            val my = (lm[0].y + lm[5].y + lm[9].y + lm[13].y + lm[17].y) / 5f
            var dx = p5.x - p2.x; var dy = p5.y - p2.y
            val len = hypot(dx, dy); dx /= len; dy /= len
            var nx = -dy; var ny = dx
            if ((mx - p2.x) * nx + (my - p2.y) * ny > 0) { nx = -nx; ny = -ny }
            for (y in 0 until n) for (x in 0 until n) {
                val vx = x - p2.x; val vy = y - p2.y
                t[y * n + x] = (vx * dx + vy * dy) / len
                out[y * n + x] = vx * nx + vy * ny
            }
        }
    }

    /** Thumb web and thumb: more than [marginMm] outside the 2–5 knuckle line. */
    fun outsideRadial(r: Radial, pxPerMm: Float, marginMm: Float = RADIAL_MARGIN_MM): BooleanArray =
        BooleanArray(r.n * r.n) { r.t[it] > -0.15f && r.t[it] < 1.15f && r.out[it] > marginMm * pxPerMm }

    /** More than [marginMm] below the wrist point along the palm axis (life/fate lines end above the wrist crease). */
    fun belowWrist(lm: List<P3>, n: Int, pxPerMm: Float, marginMm: Float = WRIST_MARGIN_MM): BooleanArray {
        var ux = lm[9].x - lm[0].x; var uy = lm[9].y - lm[0].y
        val l = hypot(ux, uy); ux /= l; uy /= l
        return BooleanArray(n * n) { i -> ((i % n) - lm[0].x) * ux + ((i / n) - lm[0].y) * uy < -marginMm * pxPerMm }
    }

    private fun median(a: FloatArray): Float {
        if (a.isEmpty()) return 0f
        val s = a.sortedArray(); val m = s.size / 2
        return if (s.size % 2 == 1) s[m] else 0.5f * (s[m - 1] + s[m])
    }

    /**
     * Grows both ends while the crease continues ([rs]: ridge map blurred 0.4 mm). [forbid]: distance (mm) to the
     * other lines; steps closer than 1 mm are not taken. [stopMm]: stop once this close to another line (the line
     * has reached it). Returns the new path and how many pixels were added at the start and the end.
     */
    fun extend(path: IntArray, rs: FloatArray, region: BooleanArray, n: Int, pxPerMm: Float, forbid: FloatArray?,
               stopMm: Float?, p: Params = Params()): Triple<IntArray, Float, Float> {
        val vals = FloatArray(path.size) { rs[path[it]] }
        val thr = p.thresholdRatio * median(vals)
        val step = max(1f, 0.8f * pxPerMm)
        val maxA = Math.toRadians(p.maxTurnDeg.toDouble()).toFloat()
        val cosTot = cos(Math.toRadians(p.totalTurnDeg.toDouble())).toFloat()
        fun one(pp: IntArray): List<Int> {
            val len = pp.size
            if (len < 4) return emptyList()
            val g = min(len - 1, max(3, (p.backMm * pxPerMm).toInt()))
            var qx = (pp[len - 1] % n).toFloat(); var qy = (pp[len - 1] / n).toFloat()
            var dx = qx - pp[len - 1 - g] % n; var dy = qy - pp[len - 1 - g] / n
            var dl = hypot(dx, dy) + 1e-9f; dx /= dl; dy /= dl
            val d0x = dx; val d0y = dy
            val ext = ArrayList<Int>()
            var weak = 0
            for (iter in 0 until (p.maxMm * pxPerMm / step).toInt()) {
                var bestV = -1f; var bx = 0f; var by = 0f; var bdx = 0f; var bdy = 0f; var braw = 0f
                for (k in 0 until 15) {
                    val a = -maxA + 2 * maxA * k / 14f
                    val c = cos(a); val s = sin(a)
                    val ex = dx * c - dy * s; val ey = dx * s + dy * c
                    val nx = qx + ex * step; val ny = qy + ey * step
                    val x = nx.roundToInt(); val y = ny.roundToInt()
                    if (x !in 0 until n || y !in 0 until n || !region[y * n + x]) continue
                    if (forbid != null && forbid[y * n + x] < 1f) continue
                    if (ex * d0x + ey * d0y < cosTot) continue
                    val raw = rs[y * n + x]
                    val v = raw * (1f - 0.25f * abs(a) / maxA)
                    if (v > bestV) { bestV = v; bx = nx; by = ny; bdx = ex; bdy = ey; braw = raw }
                }
                if (bestV < 0f) break
                if (braw < thr) {
                    weak++
                    if (weak * step > p.gapMm * pxPerMm) break          // long weak gap: stop
                    qx += dx * step; qy += dy * step                    // in a gap keep going straight
                } else {
                    weak = 0
                    qx = bx; qy = by
                    dx = 0.75f * dx + 0.25f * bdx; dy = 0.75f * dy + 0.25f * bdy
                    dl = hypot(dx, dy); dx /= dl; dy /= dl
                }
                val idx = qy.roundToInt().coerceIn(0, n - 1) * n + qx.roundToInt().coerceIn(0, n - 1)
                ext.add(idx)
                if (stopMm != null && forbid != null && weak == 0 && forbid[idx] < stopMm) break
            }
            while (ext.isNotEmpty() && rs[ext.last()] < thr) ext.removeAt(ext.size - 1)   // drop weak tail steps
            return ext
        }
        val end = one(path)
        val start = one(path.reversedArray())
        val out = IntArray(start.size + path.size + end.size)
        var o = 0
        for (i in start.indices.reversed()) out[o++] = start[i]
        for (v in path) out[o++] = v
        for (v in end) out[o++] = v
        return Triple(densify(out, n), start.size * step, end.size * step)
    }

    /** Fills the gaps between successive grid points with straight pixel runs (paths stay 8-connected). */
    fun densify(path: IntArray, n: Int): IntArray {
        if (path.size < 2) return path
        val out = ArrayList<Int>(path.size * 2)
        out.add(path[0])
        for (i in 1 until path.size) {
            val ax = path[i - 1] % n; val ay = path[i - 1] / n; val bx = path[i] % n; val by = path[i] / n
            val k = max(abs(bx - ax), abs(by - ay))
            for (s in 1..k) {
                val x = ax + ((bx - ax) * s.toFloat() / k).roundToInt(); val y = ay + ((by - ay) * s.toFloat() / k).roundToInt()
                val v = y * n + x
                if (v != out.last()) out.add(v)
            }
        }
        return out.toIntArray()
    }

    /**
     * The head line starts at the thumb–index edge. If its thumb end is more than [innerMm] inside that edge, the
     * cheapest crease path from that end to the edge band (1.5 mm inside to 6 mm outside the 2–5 line) is added,
     * unless it is longer than [maxMm] or its mean crease strength is under half of the line's own.
     */
    fun extendToEdge(path: IntArray, rs: FloatArray, region: BooleanArray, radial: Radial, pxPerMm: Float,
                     forbid: FloatArray?, maxMm: Float = 30f, innerMm: Float = 3f): Pair<IntArray, Int> {
        val n = radial.n
        val med = median(FloatArray(path.size) { rs[path[it]] }) + 1e-6f
        val flip = path[0] % n > path[path.size - 1] % n
        val p = if (flip) path.reversedArray() else path          // thumb end last
        val end = p[p.size - 1]
        if (radial.out[end] > -innerMm * pxPerMm) return path to 0
        val r = (maxMm * pxPerMm).toInt()
        val ex = end % n; val ey = end / n
        val x0 = max(0, ex - r); val x1 = min(n, ex + r + 1); val y0 = max(0, ey - r); val y1 = min(n, ey + r + 1)
        val w = x1 - x0; val h = y1 - y0
        val cost = FloatArray(w * h); val target = BooleanArray(w * h)
        var anyTarget = false
        for (y in y0 until y1) for (x in x0 until x1) {
            val i = y * n + x; val j = (y - y0) * w + (x - x0)
            if (!region[i] || (forbid != null && forbid[i] < 1f)) { cost[j] = Float.POSITIVE_INFINITY; continue }
            val g = (rs[i] / med).coerceIn(0f, 2f)
            cost[j] = (1.0 / Math.pow((g + 0.05f).toDouble(), 1.5)).toFloat()
            if (radial.t[i] > 0.25f && radial.t[i] < 1.05f && radial.out[i] > -1.5f * pxPerMm && radial.out[i] < 6f * pxPerMm) {
                target[j] = true; anyTarget = true
            }
        }
        if (!anyTarget) return path to 0
        val skip = (2 * pxPerMm).toInt()
        for (k in 0 until max(0, p.size - skip)) {
            val x = p[k] % n; val y = p[k] / n
            if (x in x0 until x1 && y in y0 until y1) cost[(y - y0) * w + (x - x0)] = Float.POSITIVE_INFINITY
        }
        val start = (ey - y0) * w + (ex - x0)
        cost[start] = cost[start].takeIf { it.isFinite() } ?: 1f
        val route = PathTracer.routeToAny(cost, w, h, start, target) ?: return path to 0
        var len = 0f; var sum = 0f
        val ext = IntArray(route.size) { (route[it] / w + y0) * n + (route[it] % w + x0) }
        for (k in 1 until ext.size) {
            len += hypot((ext[k] % n - ext[k - 1] % n).toFloat(), (ext[k] / n - ext[k - 1] / n).toFloat())
        }
        for (v in ext) sum += rs[v] / med
        if (len / pxPerMm > maxMm || sum / ext.size < 0.5f) return path to 0
        val joined = p + ext.copyOfRange(1, ext.size)
        return (if (flip) joined.reversedArray() else joined) to (ext.size - 1)
    }

    /** Straight continuation from one end of [path] along its last [backMm] (stops at the region edge). */
    fun virtualContinuation(path: IntArray, n: Int, pxPerMm: Float, region: BooleanArray, atEnd: Boolean,
                            lenMm: Float = 25f, backMm: Float = 6f): IntArray {
        val p = if (atEnd) path else path.reversedArray()
        if (p.size < 2) return IntArray(0)
        val g = min(p.size - 1, max(3, (backMm * pxPerMm).toInt()))
        val qx = (p[p.size - 1] % n).toFloat(); val qy = (p[p.size - 1] / n).toFloat()
        var dx = qx - p[p.size - 1 - g] % n; var dy = qy - p[p.size - 1 - g] / n
        val l = hypot(dx, dy) + 1e-9f; dx /= l; dy /= l
        val out = ArrayList<Int>()
        for (i in 1 until (lenMm * pxPerMm).toInt()) {
            val x = (qx + dx * i).roundToInt(); val y = (qy + dy * i).roundToInt()
            if (x !in 0 until n || y !in 0 until n || !region[y * n + x]) break
            out.add(y * n + x)
        }
        return out.toIntArray()
    }

    private fun nearest(pts: IntArray, n: Int, x: Int, y: Int): Pair<Float, Int> {
        var best = Float.MAX_VALUE; var bi = -1
        for (i in pts.indices) {
            val dx = (pts[i] % n - x).toFloat(); val dy = (pts[i] / n - y).toFloat()
            val d = dx * dx + dy * dy
            if (d < best) { best = d; bi = i }
        }
        return sqrt(best) to bi
    }

    /**
     * Head and life often share their start between thumb and index finger, and the network gives that piece one
     * name. If the head's thumb end lies on the life path, the life's part above it is added to the head; else if
     * the life's top end lies on the middle of the head, the head's thumb-side part is added to the life.
     */
    fun sharedStart(head: IntArray, life: IntArray, n: Int, pxPerMm: Float, nearMm: Float = 1.5f): Pair<IntArray, IntArray> {
        val ak = if (head[0] % n > head[head.size - 1] % n) head.reversedArray() else head      // pinky → thumb
        val hy = if (life[0] / n > life[life.size - 1] / n) life.reversedArray() else life      // top → bottom
        val (d, k) = nearest(hy, n, ak[ak.size - 1] % n, ak[ak.size - 1] / n)
        if (d / pxPerMm <= nearMm && k > 3) return (ak + hy.copyOfRange(0, k).reversedArray()) to hy
        val (d2, k2) = nearest(ak, n, hy[0] % n, hy[0] / n)
        if (d2 / pxPerMm <= nearMm && k2 < ak.size - 3) return ak to (ak.copyOfRange(k2, ak.size).reversedArray() + hy)
        return head to life
    }
}
