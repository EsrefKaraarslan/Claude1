package com.elfali.cekim.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Matrix
import android.graphics.Rect
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import com.elfali.cekim.quality.HandGeometry
import com.elfali.cekim.quality.HandPose
import com.elfali.cekim.quality.ImageMetrics
import com.elfali.cekim.quality.P3
import com.elfali.cekim.quality.RoiStats
import com.google.mediapipe.tasks.vision.core.RunningMode
import java.io.Closeable
import java.io.File
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

/**
 * A saved photo, measured.
 * [pose]: landmarks found on the photo itself, normalized to the upright photo.
 * [roi]: palm statistics at (close to) full resolution; [roiSample] is the decode step used (1 = full).
 */
data class ShotAnalysis(
    val storedW: Int,
    val storedH: Int,
    val rotation: Int,
    val pose: HandPose?,
    val roi: RoiStats?,
    val roiSample: Int,
)

class ShotAnalyzer(context: Context) : Closeable {
    private val app = context.applicationContext
    private var tracker: HandTracker? = null

    @Synchronized
    fun analyze(file: File): ShotAnalysis {
        val exif = ExifInterface(file.absolutePath)
        val rotation = exif.rotationDegrees
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val w = bounds.outWidth
        val h = bounds.outHeight
        if (w <= 0 || h <= 0) return ShotAnalysis(0, 0, rotation, null, null, 0)

        // Landmarks on a ~1280 px copy, turned upright.
        var sample = 1
        while (max(w, h) / (sample * 2) >= 1280) sample *= 2
        val small = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return ShotAnalysis(w, h, rotation, null, null, 0)
        val upright = if (rotation != 0) {
            Bitmap.createBitmap(small, 0, 0, small.width, small.height, Matrix().apply { postRotate(rotation.toFloat()) }, true)
        } else small
        val t = tracker ?: HandTracker(app, RunningMode.IMAGE).also { tracker = it }
        val pose = t.detectImage(upright)
        if (upright !== small) upright.recycle()
        small.recycle()
        if (pose == null) return ShotAnalysis(w, h, rotation, null, null, 0)

        // Palm region at full resolution, decoded straight from the stored (unrotated) pixel grid.
        val polyNorm = HandGeometry.palmPolygon(pose).map { P3(it.x / pose.frameW, it.y / pose.frameH) }
        val stored = polyNorm.map { ImageMetrics.uprightToStored(it.x, it.y, rotation) }.map { P3(it.x * w, it.y * h) }
        val x0 = floor(stored.minOf { it.x }).toInt().coerceIn(0, w - 1)
        val x1 = ceil(stored.maxOf { it.x }).toInt().coerceIn(1, w)
        val y0 = floor(stored.minOf { it.y }).toInt().coerceIn(0, h - 1)
        val y1 = ceil(stored.maxOf { it.y }).toInt().coerceIn(1, h)
        if (x1 - x0 < 16 || y1 - y0 < 16) return ShotAnalysis(w, h, rotation, pose, null, 0)
        var rs = 1
        while (max(x1 - x0, y1 - y0) / rs > 1800) rs *= 2
        val region = decodeRegion(file, Rect(x0, y0, x1, y1), rs) ?: return ShotAnalysis(w, h, rotation, pose, null, 0)
        val roi = region.roiStats(stored.map { P3((it.x - x0) / rs, (it.y - y0) / rs) })?.let {
            // Report the light direction in the upright picture, like everything else.
            val v = ImageMetrics.storedVectorToUpright(it.lightX, it.lightY, rotation)
            it.copy(lightX = v.x, lightY = v.y)
        }
        region.recycle()
        return ShotAnalysis(w, h, rotation, pose, roi, rs)
    }

    private fun decodeRegion(file: File, rect: Rect, sample: Int): Bitmap? {
        val decoder: BitmapRegionDecoder = runCatching {
            if (Build.VERSION.SDK_INT >= 31) {
                BitmapRegionDecoder.newInstance(file.absolutePath)
            } else {
                @Suppress("DEPRECATION")
                BitmapRegionDecoder.newInstance(file.absolutePath, false)
            }
        }.getOrNull() ?: return null
        return try {
            decoder.decodeRegion(rect, BitmapFactory.Options().apply { inSampleSize = sample })
        } finally {
            decoder.recycle()
        }
    }

    /** An upright, screen-sized copy for showing the shot. */
    fun preview(file: File, maxSide: Int = 1400): Bitmap? {
        val rotation = ExifInterface(file.absolutePath).rotationDegrees
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val b = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        if (rotation == 0) return b
        val r = Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(rotation.toFloat()) }, true)
        b.recycle()
        return r
    }

    /** The palm at (close to) full resolution, upright, for checking that the creases are sharp. */
    fun palmCrop(file: File, a: ShotAnalysis, maxSide: Int = 1200): Bitmap? {
        val pose = a.pose ?: return null
        if (a.storedW <= 0) return null
        val poly = HandGeometry.palmPolygon(pose, shrink = 1.1f).map { P3(it.x / pose.frameW, it.y / pose.frameH) }
        val stored = poly.map { ImageMetrics.uprightToStored(it.x, it.y, a.rotation) }
        val x0 = (stored.minOf { it.x } * a.storedW).toInt().coerceIn(0, a.storedW - 1)
        val x1 = (stored.maxOf { it.x } * a.storedW).toInt().coerceIn(x0 + 1, a.storedW)
        val y0 = (stored.minOf { it.y } * a.storedH).toInt().coerceIn(0, a.storedH - 1)
        val y1 = (stored.maxOf { it.y } * a.storedH).toInt().coerceIn(y0 + 1, a.storedH)
        var s = 1
        while (max(x1 - x0, y1 - y0) / s > maxSide) s *= 2
        val b = decodeRegion(file, Rect(x0, y0, x1, y1), s) ?: return null
        if (a.rotation == 0) return b
        val r = Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(a.rotation.toFloat()) }, true)
        b.recycle()
        return r
    }

    @Synchronized
    override fun close() {
        tracker?.close()
        tracker = null
    }
}
