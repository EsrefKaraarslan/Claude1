package com.elfali.cekim.lines

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Image filters on row-major float grids (w×h), the small subset of OpenCV/SciPy the line pipeline needs. */
object Filters {
    /** Sampled Gaussian (order 0), first derivative (1) or second derivative (2), like scipy.ndimage (truncate 4). */
    fun kernel(sigma: Float, order: Int, truncate: Float = 4f): FloatArray {
        val r = max(1, (truncate * sigma + 0.5f).toInt())
        val s2 = sigma * sigma
        val phi = FloatArray(2 * r + 1) { exp(-0.5f * (it - r) * (it - r) / s2) }
        val sum = phi.sum()
        for (i in phi.indices) phi[i] /= sum
        return when (order) {
            0 -> phi
            1 -> FloatArray(phi.size) { -(it - r) / s2 * phi[it] }
            else -> FloatArray(phi.size) { val x = (it - r).toFloat(); (x * x - s2) / (s2 * s2) * phi[it] }
        }
    }

    /** scipy "reflect" (half-sample symmetric) index. */
    private fun refl(i: Int, n: Int): Int {
        if (n == 1) return 0
        var k = i
        val p = 2 * n
        k %= p; if (k < 0) k += p
        return if (k < n) k else p - 1 - k
    }

    /** Convolution along x (axis=1). The kernel is applied as a convolution, as scipy does. */
    fun convX(src: FloatArray, w: Int, h: Int, k: FloatArray): FloatArray {
        val r = k.size / 2
        val out = FloatArray(src.size)
        val row = FloatArray(w + 2 * r)
        for (y in 0 until h) {
            val o = y * w
            for (i in row.indices) row[i] = src[o + refl(i - r, w)]
            for (x in 0 until w) {
                var a = 0f
                for (j in k.indices) a += k[k.size - 1 - j] * row[x + j]
                out[o + x] = a
            }
        }
        return out
    }

    /** Convolution along y (axis=0). */
    fun convY(src: FloatArray, w: Int, h: Int, k: FloatArray): FloatArray {
        val r = k.size / 2
        val out = FloatArray(src.size)
        val col = FloatArray(h + 2 * r)
        for (x in 0 until w) {
            for (i in col.indices) col[i] = src[refl(i - r, h) * w + x]
            for (y in 0 until h) {
                var a = 0f
                for (j in k.indices) a += k[k.size - 1 - j] * col[y + j]
                out[y * w + x] = a
            }
        }
        return out
    }

    fun gaussian(src: FloatArray, w: Int, h: Int, sigma: Float): FloatArray {
        if (sigma <= 0f) return src.copyOf()
        val k = kernel(sigma, 0, 3f)
        return convY(convX(src, w, h, k), w, h, k)
    }

    /** Three box blurs ≈ Gaussian of [sigma]; O(1) per pixel, for very wide blurs (background removal). */
    fun boxGaussian(src: FloatArray, w: Int, h: Int, sigma: Float): FloatArray {
        // Box width for 3 passes: w_ideal = sqrt(12σ²/3 + 1).
        val r = max(1, ((sqrt(4f * sigma * sigma + 1f) - 1f) / 2f).roundToInt())
        var a = src
        repeat(3) { a = boxY(boxX(a, w, h, r), w, h, r) }
        return a
    }

    private fun boxX(src: FloatArray, w: Int, h: Int, r: Int): FloatArray {
        val out = FloatArray(src.size)
        val n = 2 * r + 1
        for (y in 0 until h) {
            val o = y * w
            var s = 0f
            for (i in -r..r) s += src[o + refl(i, w)]
            for (x in 0 until w) {
                out[o + x] = s / n
                s += src[o + refl(x + r + 1, w)] - src[o + refl(x - r, w)]
            }
        }
        return out
    }

    private fun boxY(src: FloatArray, w: Int, h: Int, r: Int): FloatArray {
        val out = FloatArray(src.size)
        val n = 2 * r + 1
        for (x in 0 until w) {
            var s = 0f
            for (i in -r..r) s += src[refl(i, h) * w + x]
            for (y in 0 until h) {
                out[y * w + x] = s / n
                s += src[refl(y + r + 1, h) * w + x] - src[refl(y - r, h) * w + x]
            }
        }
        return out
    }

    /** Value below which [q] (0..1) of the samples fall (every [step]-th pixel). */
    fun percentile(a: FloatArray, q: Float, step: Int = 1): Float {
        val s = FloatArray((a.size + step - 1) / step) { a[it * step] }
        s.sort()
        val pos = q * (s.size - 1)
        val i = pos.toInt().coerceIn(0, s.size - 1)
        val j = min(s.size - 1, i + 1)
        return s[i] + (s[j] - s[i]) * (pos - i)
    }

    /** OpenCV INTER_LINEAR resize (half-pixel centres) of a square float map, n → m. */
    fun resizeLinear(src: FloatArray, n: Int, m: Int): FloatArray {
        val out = FloatArray(m * m)
        val sc = n.toFloat() / m
        val x0 = IntArray(m); val fx = FloatArray(m)
        for (i in 0 until m) {
            val s = ((i + 0.5f) * sc - 0.5f).coerceAtLeast(0f)
            val k = min(n - 1, s.toInt())
            x0[i] = k; fx[i] = if (k >= n - 1) 0f else s - k
        }
        for (y in 0 until m) {
            val ya = x0[y]; val yb = min(n - 1, ya + 1); val wy = fx[y]
            for (x in 0 until m) {
                val xa = x0[x]; val xb = min(n - 1, xa + 1); val wx = fx[x]
                val top = src[ya * n + xa] * (1 - wx) + src[ya * n + xb] * wx
                val bot = src[yb * n + xa] * (1 - wx) + src[yb * n + xb] * wx
                out[y * m + x] = top * (1 - wy) + bot * wy
            }
        }
        return out
    }

    /** Nearest-neighbour resize of a square mask, n → m (OpenCV INTER_NEAREST). */
    fun resizeNearest(src: BooleanArray, n: Int, m: Int): BooleanArray {
        val out = BooleanArray(m * m)
        for (y in 0 until m) {
            val sy = min(n - 1, (y * n) / m)
            for (x in 0 until m) out[y * m + x] = src[sy * n + min(n - 1, (x * n) / m)]
        }
        return out
    }

    /** Bilinear sample of a square map at (x, y) pixel coordinates; outside → 0. */
    fun sample(a: FloatArray, n: Int, x: Float, y: Float, off: Int = 0): Float {
        if (x < -0.5f || y < -0.5f || x > n - 0.5f || y > n - 0.5f) return 0f
        val xc = x.coerceIn(0f, n - 1f); val yc = y.coerceIn(0f, n - 1f)
        val xa = xc.toInt(); val ya = yc.toInt()
        val xb = min(n - 1, xa + 1); val yb = min(n - 1, ya + 1)
        val wx = xc - xa; val wy = yc - ya
        val top = a[off + ya * n + xa] * (1 - wx) + a[off + ya * n + xb] * wx
        val bot = a[off + yb * n + xa] * (1 - wx) + a[off + yb * n + xb] * wx
        return top * (1 - wy) + bot * wy
    }

    /**
     * Exact Euclidean distance (pixels) from every pixel to the nearest pixel where [feature] is true
     * (Felzenszwalb–Huttenlocher). No feature pixel at all → +∞ everywhere.
     */
    fun distance(feature: BooleanArray, w: Int, h: Int): FloatArray {
        val inf = 1e20f
        val f = FloatArray(feature.size) { if (feature[it]) 0f else inf }
        val tmp = FloatArray(max(w, h)); val d = FloatArray(max(w, h))
        val v = IntArray(max(w, h)); val z = FloatArray(max(w, h) + 1)
        for (x in 0 until w) {
            for (y in 0 until h) tmp[y] = f[y * w + x]
            dt1(tmp, h, d, v, z)
            for (y in 0 until h) f[y * w + x] = d[y]
        }
        for (y in 0 until h) {
            for (x in 0 until w) tmp[x] = f[y * w + x]
            dt1(tmp, w, d, v, z)
            for (x in 0 until w) f[y * w + x] = d[x]
        }
        for (i in f.indices) f[i] = if (f[i] >= inf / 2) Float.POSITIVE_INFINITY else sqrt(f[i])
        return f
    }

    private fun dt1(f: FloatArray, n: Int, d: FloatArray, v: IntArray, z: FloatArray) {
        var k = 0
        v[0] = 0; z[0] = Float.NEGATIVE_INFINITY; z[1] = Float.POSITIVE_INFINITY
        fun cut(q: Int, p: Int) = ((f[q] + q.toFloat() * q) - (f[p] + p.toFloat() * p)) / (2f * q - 2f * p)
        for (q in 1 until n) {
            var s = cut(q, v[k])
            while (s <= z[k]) { k--; s = cut(q, v[k]) }
            k++
            v[k] = q; z[k] = s; z[k + 1] = Float.POSITIVE_INFINITY
        }
        k = 0
        for (q in 0 until n) {
            while (z[k + 1] < q) k++
            val dq = (q - v[k]).toFloat()
            d[q] = dq * dq + f[v[k]]
        }
    }

    /** Dilation / erosion by a disc of radius [r] pixels (via the distance transform). */
    fun dilate(m: BooleanArray, w: Int, h: Int, r: Float): BooleanArray {
        val d = distance(m, w, h)
        return BooleanArray(m.size) { d[it] <= r }
    }

    fun erode(m: BooleanArray, w: Int, h: Int, r: Float): BooleanArray {
        // The image frame does not erode (OpenCV's default erode border), only background pixels do.
        val d = distance(BooleanArray(m.size) { !m[it] }, w, h)
        return BooleanArray(m.size) { m[it] && d[it] > r }
    }

    /** Holes (background not connected to the image border) filled in. */
    fun fillHoles(m: BooleanArray, w: Int, h: Int): BooleanArray {
        val out = BooleanArray(m.size) { true }
        val q = java.util.ArrayDeque<Int>()
        fun seed(i: Int) { if (!m[i] && out[i]) { out[i] = false; q.add(i) } }
        for (x in 0 until w) { seed(x); seed((h - 1) * w + x) }
        for (y in 0 until h) { seed(y * w); seed(y * w + w - 1) }
        while (q.isNotEmpty()) {
            val i = q.poll(); val x = i % w; val y = i / w
            if (x > 0) seed(i - 1); if (x < w - 1) seed(i + 1)
            if (y > 0) seed(i - w); if (y < h - 1) seed(i + w)
        }
        return out
    }
}
