package com.elfali.cekim.lines

import kotlin.math.max
import kotlin.math.sqrt

/**
 * Crease (dark ridge) strength, boru.py sirt_haritasi(): L channel minus a 6 mm background blur, then the 2-D Sato
 * tubeness for dark lines (σ²·max(λmax, 0) of the Gaussian Hessian, max over σ = 0.35, 0.55, 0.8 mm), divided by
 * its 99.5th percentile and clipped to 0..1.
 */
object Ridge {
    val SIGMAS_MM = floatArrayOf(0.35f, 0.55f, 0.8f)

    fun map(gray: FloatArray, w: Int, h: Int, pxPerMm: Float): FloatArray {
        val bg = Filters.boxGaussian(gray, w, h, 6f * pxPerMm)
        // Dark ridges: Sato is applied to the negated image when black_ridges=False, i.e. here we keep the image
        // as is and take the largest eigenvalue (a dark valley has positive curvature across it).
        val img = FloatArray(gray.size) { gray[it] - bg[it] }
        val best = FloatArray(gray.size)
        for (smm in SIGMAS_MM) {
            val s = smm * pxPerMm
            val g0 = Filters.kernel(s, 0); val g1 = Filters.kernel(s, 1); val g2 = Filters.kernel(s, 2)
            val xx = Filters.convY(Filters.convX(img, w, h, g2), w, h, g0)
            val yy = Filters.convY(Filters.convX(img, w, h, g0), w, h, g2)
            val xy = Filters.convY(Filters.convX(img, w, h, g1), w, h, g1)
            val s2 = s * s
            for (i in best.indices) {
                val a = xx[i]; val c = yy[i]; val b = xy[i]
                val half = 0.5f * (a - c)
                val lmax = 0.5f * (a + c) + sqrt(half * half + b * b)
                val v = s2 * max(lmax, 0f)
                if (v > best[i]) best[i] = v
            }
        }
        val q = Filters.percentile(best, 0.995f, step = 3) + 1e-6f
        for (i in best.indices) best[i] = (best[i] / q).coerceIn(0f, 1f)
        return best
    }
}
