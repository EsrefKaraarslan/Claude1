package com.elfali.cekim.lines

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import com.elfali.cekim.camera.ShotAnalysis
import com.elfali.cekim.quality.HandPose
import com.elfali.cekim.quality.LM
import com.elfali.cekim.quality.P3
import org.json.JSONObject
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.exp
import kotlin.math.hypot

/** Lines found on one photo. Points are in upright full-resolution photo pixels ([imageW]×[imageH]). */
data class LineResult(
    val lines: List<PalmLine>,
    val imageW: Int,
    val imageH: Int,
    val pxPerMm: Float,
    val mirrored: Boolean,
    val model: String,
    val millis: Long,
)

/**
 * Runs the palm-line network (assets/cizgi_modeli.tflite, trained with the Python tools in
 * docs/el-fali/araclar/otomatik-tespit) on a saved photo: canonical palm crop → Lab input → line and line-name
 * maps (averaged over three slightly turned crops) → named lines put on the photo's own creases. Same steps as boru.py.
 */
class LineDetector(context: Context) : Closeable {
    private val app = context.applicationContext
    private var interpreter: Interpreter? = null
    private val info: JSONObject = runCatching {
        JSONObject(app.assets.open(INFO).bufferedReader().use { it.readText() })
    }.getOrDefault(JSONObject())
    val size: Int = info.optInt("K", 384)
    val threshold: Float = info.optDouble("esik", 0.5).toFloat()
    val modelTag: String = info.optString("surum", "?")

    val available: Boolean get() = runCatching { app.assets.openFd(MODEL).close(); true }.getOrDefault(false)

    private fun interp(): Interpreter = interpreter ?: run {
        val fd = app.assets.openFd(MODEL)
        val buf = FileInputStream(fd.fileDescriptor).channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
        fd.close()
        Interpreter(buf, Interpreter.Options().setNumThreads(4)).also { interpreter = it }
    }

    @Synchronized
    fun detect(file: File, a: ShotAnalysis): LineResult? {
        val pose = a.pose ?: return null
        if (a.storedW <= 0) return null
        val t0 = System.currentTimeMillis()
        val rot = a.rotation
        val upW = if (rot % 180 == 0) a.storedW else a.storedH
        val upH = if (rot % 180 == 0) a.storedH else a.storedW
        val px = pose.image.map { P3(it.x * upW, it.y * upH) }
        val pxPerMm = pixelsPerMm(px, pose)
        val frame = CanonicalFrame.of(px, size)
        val canonPts = px.map { frame.map(it.x, it.y) }
        val canonPxPerMm = pxPerMm * frame.scale
        val bmp = decode(file, frame.scale * HI_FACTOR) ?: return null
        try {
            val n = size * size
            val c = size / 2f
            val p = FloatArray(n); val q = FloatArray(4 * n)
            var base: IntArray? = null
            // Test-time augmentation: the crop turned by −8°, 0°, +8°; outputs turned back and averaged (boru.py).
            for (deg in TTA_DEG) {
                val r = Math.toRadians(deg.toDouble())
                val cs = kotlin.math.cos(r).toFloat(); val sn = kotlin.math.sin(r).toFloat()
                // canonical v → rotated u = R(v − c) + c
                val fa = frame.a
                val ra = floatArrayOf(
                    cs * fa[0] - sn * fa[3], cs * fa[1] - sn * fa[4], cs * (fa[2] - c) - sn * (fa[5] - c) + c,
                    sn * fa[0] + cs * fa[3], sn * fa[1] + cs * fa[4], sn * (fa[2] - c) + cs * (fa[5] - c) + c,
                )
                val argb = draw(bmp, a.storedW, a.storedH, rot, ra, size)
                if (deg == 0f) base = argb
                val pts = px.map { P3(ra[0] * it.x + ra[1] * it.y + ra[2], ra[3] * it.x + ra[4] * it.y + ra[5]) }
                val roi = PalmMask.mask(pts, size, canonPxPerMm, 12f, argb)
                val (pa, qa) = run(LabNorm.input(argb, roi, size))
                val w = 1f / TTA_DEG.size
                for (y in 0 until size) for (x in 0 until size) {
                    val i = y * size + x
                    if (deg == 0f) {
                        p[i] += w * pa[i]; for (k in 0..3) q[k * n + i] += w * qa[k * n + i]
                    } else {
                        val ux = cs * (x - c) - sn * (y - c) + c; val uy = sn * (x - c) + cs * (y - c) + c
                        p[i] += w * Filters.sample(pa, size, ux, uy)
                        for (k in 0..3) q[k * n + i] += w * Filters.sample(qa, size, ux, uy, k * n)
                    }
                }
            }
            val region = PalmMask.mask(canonPts, size, canonPxPerMm, 16f, base)
            for (i in 0 until n) if (!region[i]) p[i] = 0f
            val fh = frame.a.map { it * HI_FACTOR }.toFloatArray()
            val hi = HiRes(draw(bmp, a.storedW, a.storedH, rot, fh, size * HI_FACTOR), HI_FACTOR, canonPts)
            val lines = LineExtractor.extract(p, q, size, threshold, canonPxPerMm, frame, pxPerMm, region, hi)
            return LineResult(lines, upW, upH, pxPerMm, frame.mirrored, modelTag, System.currentTimeMillis() - t0)
        } finally {
            bmp.recycle()
        }
    }

    /** One network pass: line probability (sigmoid) and name probabilities (softmax), size² and 4·size². */
    private fun run(chw: FloatArray): Pair<FloatArray, FloatArray> {
        val n = size * size
        val input = ByteBuffer.allocateDirect(4 * 3 * n).order(ByteOrder.nativeOrder())
        for (i in 0 until n) { input.putFloat(chw[i]); input.putFloat(chw[n + i]); input.putFloat(chw[2 * n + i]) }
        input.rewind()
        val output = ByteBuffer.allocateDirect(4 * 5 * n).order(ByteOrder.nativeOrder())
        interp().run(input, output)
        output.rewind()
        val fb = output.asFloatBuffer()
        val p = FloatArray(n); val q = FloatArray(4 * n)
        val o = FloatArray(5)
        for (i in 0 until n) {
            fb.get(o)
            p[i] = 1f / (1f + exp(-o[0]))
            var m = o[1]; for (k in 2..4) if (o[k] > m) m = o[k]
            var s = 0f; for (k in 1..4) s += exp(o[k] - m)
            for (k in 1..4) q[(k - 1) * n + i] = exp(o[k] - m) / s
        }
        return p to q
    }

    /** Image pixels per millimetre from MediaPipe's metric world landmarks (median over four palm bones). */
    private fun pixelsPerMm(px: List<P3>, pose: HandPose): Float {
        val pairs = listOf(LM.WRIST to LM.MIDDLE_MCP, LM.INDEX_MCP to LM.PINKY_MCP, LM.WRIST to LM.INDEX_MCP, LM.WRIST to LM.PINKY_MCP)
        val r = pairs.mapNotNull { (i, j) ->
            val dw = (pose.world[i] - pose.world[j]).norm() * 1000f
            if (dw > 1e-3f) hypot(px[i].x - px[j].x, px[i].y - px[j].y) / dw else null
        }.sorted()
        return if (r.isEmpty()) 10f else if (r.size % 2 == 1) r[r.size / 2] else 0.5f * (r[r.size / 2 - 1] + r[r.size / 2])
    }

    /**
     * Decodes the photo with the largest power-of-two step that still leaves at least one source pixel per output
     * pixel at [scale] output pixels per image pixel.
     */
    private fun decode(file: File, scale: Float): Bitmap? {
        var sample = 1
        while (scale * sample * 2 <= 1f) sample *= 2
        return BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    /** Draws the decoded photo through the affine [aff] (upright image pixels → output pixels) into out×out (white outside). */
    private fun draw(bmp: Bitmap, sw: Int, sh: Int, rot: Int, aff: FloatArray, out: Int): IntArray {
        val m = Matrix()
        m.postScale(sw.toFloat() / bmp.width, sh.toFloat() / bmp.height)        // sampled → stored pixels
        m.postRotate(rot.toFloat())                                               // stored → upright (about origin)
        val r = RectF(0f, 0f, sw.toFloat(), sh.toFloat())
        Matrix().apply { postRotate(rot.toFloat()) }.mapRect(r)
        m.postTranslate(-r.left, -r.top)
        val c = Matrix().apply { setValues(floatArrayOf(aff[0], aff[1], aff[2], aff[3], aff[4], aff[5], 0f, 0f, 1f)) }
        m.postConcat(c)
        val o = Bitmap.createBitmap(out, out, Bitmap.Config.ARGB_8888)
        val cv = Canvas(o)
        cv.drawColor(Color.WHITE)
        cv.drawBitmap(bmp, m, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        val px = IntArray(out * out)
        o.getPixels(px, 0, out, 0, 0, out, out)
        o.recycle()
        return px
    }

    @Synchronized
    override fun close() {
        interpreter?.close()
        interpreter = null
    }

    companion object {
        const val MODEL = "cizgi_modeli.tflite"
        const val INFO = "cizgi_modeli.json"
        /** Photo-detail grid = network grid × this (≈5–6 px/mm; measured as accurate as the photo's full detail). */
        const val HI_FACTOR = 2
        val TTA_DEG = floatArrayOf(-8f, 0f, 8f)
    }
}
