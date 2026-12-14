package com.elfali.cekim.camera

import android.graphics.Bitmap
import com.elfali.cekim.quality.ImageMetrics
import com.elfali.cekim.quality.Luma
import com.elfali.cekim.quality.P3
import com.elfali.cekim.quality.RoiStats
import kotlin.math.ceil
import kotlin.math.floor

/** Palm-region statistics of a bitmap; [poly] is in the bitmap's pixel coordinates. */
fun Bitmap.roiStats(poly: List<P3>): RoiStats? {
    if (poly.size < 3) return null
    val x0 = floor(poly.minOf { it.x }).toInt().coerceIn(0, width - 1)
    val x1 = ceil(poly.maxOf { it.x }).toInt().coerceIn(0, width - 1)
    val y0 = floor(poly.minOf { it.y }).toInt().coerceIn(0, height - 1)
    val y1 = ceil(poly.maxOf { it.y }).toInt().coerceIn(0, height - 1)
    val w = x1 - x0 + 1
    val h = y1 - y0 + 1
    if (w < 8 || h < 8) return null
    val px = IntArray(w * h)
    getPixels(px, 0, w, x0, y0, w, h)
    return ImageMetrics.roiStats(Luma.fromArgb(w, h, px), poly.map { P3(it.x - x0, it.y - y0) })
}
