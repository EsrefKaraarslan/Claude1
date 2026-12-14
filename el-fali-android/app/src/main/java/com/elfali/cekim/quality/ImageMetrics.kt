package com.elfali.cekim.quality

import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Grey image, values 0..255, row-major. */
class Luma(val w: Int, val h: Int, val v: IntArray) {
    init { require(v.size == w * h) }
    operator fun get(x: Int, y: Int) = v[y * w + x]

    companion object {
        /** From ARGB pixels (as Bitmap.getPixels gives them). Rec. 601 weights. */
        fun fromArgb(w: Int, h: Int, argb: IntArray): Luma {
            val out = IntArray(w * h)
            for (i in out.indices) {
                val c = argb[i]
                val r = (c shr 16) and 0xff; val g = (c shr 8) and 0xff; val b = c and 0xff
                out[i] = (r * 299 + g * 587 + b * 114) / 1000
            }
            return Luma(w, h, out)
        }
    }
}

/**
 * Measurements over the palm region.
 * [sharpness]: variance of the 4-neighbour Laplacian (higher = sharper; only comparable between shots of one camera).
 * [lightX]/[lightY]: brightness gradient across the palm (grey levels per palm radius), pointing toward the light.
 */
data class RoiStats(
    val pixels: Int,
    val mean: Float,
    val clippedHigh: Float,
    val clippedLow: Float,
    val sharpness: Float,
    val lightX: Float,
    val lightY: Float,
) {
    /** Direction the light comes from, in image degrees (0 = from the right, 90 = from below). */
    val lightAngleDeg: Float get() = Math.toDegrees(atan2(lightY.toDouble(), lightX.toDouble())).toFloat()
    val lightStrength: Float get() = sqrt(lightX * lightX + lightY * lightY)
}

object ImageMetrics {

    fun inPolygon(x: Float, y: Float, poly: List<P3>): Boolean {
        var inside = false
        var j = poly.size - 1
        for (i in poly.indices) {
            val a = poly[i]; val b = poly[j]
            if ((a.y > y) != (b.y > y) && x < (b.x - a.x) * (y - a.y) / (b.y - a.y) + a.x) inside = !inside
            j = i
        }
        return inside
    }

    /**
     * Pixel spans of [poly] on each row (pixel centres), clipped to [x0]..[x1]: pairs of first and last x.
     * Scanline fill, so the cost grows with rows × edges rather than pixels × edges.
     */
    private inline fun forEachSpan(poly: List<P3>, y0: Int, y1: Int, x0: Int, x1: Int, f: (y: Int, a: Int, b: Int) -> Unit) {
        val xs = FloatArray(poly.size)
        for (y in y0..y1) {
            val yc = y + 0.5f
            var k = 0
            var j = poly.size - 1
            for (i in poly.indices) {
                val a = poly[i]; val b = poly[j]
                if ((a.y > yc) != (b.y > yc)) xs[k++] = (b.x - a.x) * (yc - a.y) / (b.y - a.y) + a.x
                j = i
            }
            xs.sort(0, k)
            var m = 0
            while (m + 1 < k) {
                // Pixel x is inside when its centre x + 0.5 lies between the two crossings.
                val a = max(x0, ceil(xs[m] - 0.5f).toInt())
                val b = min(x1, floor(xs[m + 1] - 0.5f).toInt())
                if (b >= a) f(y, a, b)
                m += 2
            }
        }
    }

    /** Statistics of [l] inside [poly] (pixel coordinates of [l]). Returns null if the region is too small. */
    fun roiStats(l: Luma, poly: List<P3>): RoiStats? {
        if (poly.size < 3) return null
        // Keep one pixel of border so the Laplacian has neighbours.
        val x0 = max(1, floor(poly.minOf { it.x }).toInt())
        val x1 = min(l.w - 2, ceil(poly.maxOf { it.x }).toInt())
        val y0 = max(1, floor(poly.minOf { it.y }).toInt())
        val y1 = min(l.h - 2, ceil(poly.maxOf { it.y }).toInt())
        if (x1 <= x0 || y1 <= y0) return null
        // Coordinates relative to the box centre keep the sums well conditioned.
        val ox = (x0 + x1) / 2.0
        val oy = (y0 + y1) / 2.0

        var n = 0L
        var hi = 0L; var lo = 0L
        var sl = 0.0; var lapSum = 0.0; var lapSq = 0.0
        var sx = 0.0; var sy = 0.0; var sxx = 0.0; var syy = 0.0; var sxy = 0.0; var sxl = 0.0; var syl = 0.0
        val v = l.v
        val w = l.w
        forEachSpan(poly, y0, y1, x0, x1) { y, a, b ->
            val row = y * w
            for (x in a..b) {
                val c = v[row + x]
                n++
                if (c >= 250) hi++
                if (c <= 8) lo++
                val lap = (4 * c - v[row + x - 1] - v[row + x + 1] - v[row - w + x] - v[row + w + x]).toDouble()
                lapSum += lap; lapSq += lap * lap
                val dx = x - ox; val dy = y - oy
                sl += c; sx += dx; sy += dy
                sxx += dx * dx; syy += dy * dy; sxy += dx * dy
                sxl += dx * c; syl += dy * c
            }
        }
        if (n < 50) return null
        val nd = n.toDouble()
        val mean = sl / nd
        val lapMean = lapSum / nd
        val lapVar = lapSq / nd - lapMean * lapMean

        // Least-squares plane L = a + b·x + c·y over the region (centred sums), scaled to the region radius.
        val cx = sx / nd; val cy = sy / nd
        val cxx = sxx - nd * cx * cx
        val cyy = syy - nd * cy * cy
        val cxy = sxy - nd * cx * cy
        val cxl = sxl - nd * cx * mean
        val cyl = syl - nd * cy * mean
        val radius = sqrt((cxx + cyy) / nd).coerceAtLeast(1e-6)
        val det = cxx * cyy - cxy * cxy
        var gx = 0.0; var gy = 0.0
        if (det > 1e-9) {
            gx = (cyy * cxl - cxy * cyl) / det
            gy = (cxx * cyl - cxy * cxl) / det
        }
        return RoiStats(
            pixels = n.toInt(),
            mean = mean.toFloat(),
            clippedHigh = (hi.toDouble() / nd).toFloat(),
            clippedLow = (lo.toDouble() / nd).toFloat(),
            sharpness = lapVar.toFloat(),
            lightX = (gx * radius).toFloat(),
            lightY = (gy * radius).toFloat(),
        )
    }

    /**
     * Maps a point from the upright image (as displayed) to the stored pixel grid, both normalized 0..1.
     * [rotationDeg] is the clockwise rotation that turns the stored image upright (EXIF orientation).
     */
    fun uprightToStored(u: Float, v: Float, rotationDeg: Int): P3 = when (((rotationDeg % 360) + 360) % 360) {
        90 -> P3(v, 1f - u)
        180 -> P3(1f - u, 1f - v)
        270 -> P3(1f - v, u)
        else -> P3(u, v)
    }

    /** Inverse of [uprightToStored]. */
    fun storedToUpright(x: Float, y: Float, rotationDeg: Int): P3 = when (((rotationDeg % 360) + 360) % 360) {
        90 -> P3(1f - y, x)
        180 -> P3(1f - x, 1f - y)
        270 -> P3(y, 1f - x)
        else -> P3(x, y)
    }

    /** Turns a direction measured on the stored pixel grid into the upright image (see [uprightToStored]). */
    fun storedVectorToUpright(dx: Float, dy: Float, rotationDeg: Int): P3 = when (((rotationDeg % 360) + 360) % 360) {
        90 -> P3(-dy, dx)
        180 -> P3(-dx, -dy)
        270 -> P3(dy, -dx)
        else -> P3(dx, dy)
    }
}
