package com.elfali.cekim.lines

import com.elfali.cekim.quality.P3
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * End-to-end parity with the Python pipeline (boru.py) on real photos: the Python tool android_fikstur.py writes
 * the network output, palm region, 2× canonical photo crop and Python's own lines; this test runs the Kotlin
 * extractor on the same data and compares the lines. Runs only when KOTLIN_FIKSTUR names such folders
 * (comma-separated): the fixtures come from personal photos and are not part of the repository.
 */
class LineParityTest {
    private fun floats(f: File): FloatArray {
        val b = ByteBuffer.wrap(f.readBytes()).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
        return FloatArray(b.remaining()).also { b.get(it) }
    }

    private fun ints(f: File): IntArray {
        val b = ByteBuffer.wrap(f.readBytes()).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer()
        return IntArray(b.remaining()).also { b.get(it) }
    }

    /** Mean distance (mm) from the points of [a] to the polyline [b], and the max over both end points. */
    private fun compare(a: List<P3>, b: List<P3>, pxPerMm: Float): Triple<Float, Float, Float> {
        fun d(p: P3, l: List<P3>): Float {
            var best = Float.MAX_VALUE
            for (i in 1 until l.size) {
                val ax = l[i - 1].x; val ay = l[i - 1].y; val dx = l[i].x - ax; val dy = l[i].y - ay
                val l2 = dx * dx + dy * dy
                val t = if (l2 <= 0f) 0f else (((p.x - ax) * dx + (p.y - ay) * dy) / l2).coerceIn(0f, 1f)
                best = min(best, hypot(ax + t * dx - p.x, ay + t * dy - p.y))
            }
            return best
        }
        val mean = a.map { d(it, b) }.average().toFloat() / pxPerMm
        val e1 = min(hypot(a.first().x - b.first().x, a.first().y - b.first().y) + hypot(a.last().x - b.last().x, a.last().y - b.last().y),
            hypot(a.first().x - b.last().x, a.first().y - b.last().y) + hypot(a.last().x - b.first().x, a.last().y - b.first().y))
        val worstEnd = max(
            min(hypot(a.first().x - b.first().x, a.first().y - b.first().y), hypot(a.first().x - b.last().x, a.first().y - b.last().y)),
            min(hypot(a.last().x - b.first().x, a.last().y - b.first().y), hypot(a.last().x - b.last().x, a.last().y - b.last().y)),
        ) / pxPerMm
        return Triple(mean, worstEnd, e1 / pxPerMm)
    }

    @Test
    fun kotlinLinesMatchPython() {
        val dirs = System.getenv("KOTLIN_FIKSTUR")?.split(',')?.map { File(it.trim()) }?.filter { File(it, "meta.txt").exists() }
        assumeTrue("KOTLIN_FIKSTUR not set", !dirs.isNullOrEmpty())
        val report = StringBuilder()
        var bad = 0
        for (dir in dirs!!) {
            val meta = HashMap<String, List<String>>()
            val pyLines = HashMap<String, Pair<Float, List<P3>>>()
            File(dir, "meta.txt").forEachLine { l ->
                val t = l.trim().split(' ')
                if (t[0] == "line") {
                    val v = t.drop(3).map { it.toFloat() }
                    pyLines[t[1]] = t[2].toFloat() to v.chunked(2).map { P3(it[0], it[1]) }
                } else meta[t[0]] = t.drop(1)
            }
            val k = meta.getValue("K")[0].toInt(); val f = meta.getValue("factor")[0].toInt()
            val m = meta.getValue("M").map { it.toFloat() }.toFloatArray()
            val frame = CanonicalFrame(m, meta.getValue("mirrored")[0] == "1", meta.getValue("L")[0].toFloat(), k)
            val pts = meta.getValue("canonPts").map { it.toFloat() }.chunked(2).map { P3(it[0], it[1]) }
            val region = File(dir, "region.u8").readBytes().map { it.toInt() != 0 }.toBooleanArray()
            val t0 = System.currentTimeMillis()
            val lines = LineExtractor.extract(
                floats(File(dir, "P.f32")), floats(File(dir, "Q.f32")), k, meta.getValue("threshold")[0].toFloat(),
                meta.getValue("canonPxPerMm")[0].toFloat(), frame, meta.getValue("imagePxPerMm")[0].toFloat(), region,
                HiRes(ints(File(dir, "argb.i32")), f, pts),
            )
            val ms = System.currentTimeMillis() - t0
            run {   // chain ends on the network grid, for comparison with boru.cizgi_uclari
                val p = floats(File(dir, "P.f32")); val q = floats(File(dir, "Q.f32")); val n = k * k
                val thr = meta.getValue("threshold")[0].toFloat(); val cp = meta.getValue("canonPxPerMm")[0].toFloat()
                for (name in LineName.entries) {
                    val msk = BooleanArray(n) { i ->
                        var b = 0; var bv = q[i]; for (c in 1..3) if (q[c * n + i] > bv) { bv = q[c * n + i]; b = c }
                        p[i] > thr && b + 1 == name.id
                    }
                    val all = Fragments.of(Skeleton.thin(msk, k, k), k, k, minPx = 4)
                    val ps = all.filter { it.size >= 6f * cp }.sortedByDescending { it.size }
                    if (ps.isEmpty()) continue
                    val small = all.filter { it.size >= 2.5f * cp && it.size < 6f * cp }
                    val (cnt, e) = LineExtractor.chain(ps[0], ps.drop(1) + small, k, cp)
                    report.append("  chain ${name.tag}: pieces ${all.map { it.size }} used $cnt ends (r,c) ${e.map { "${it / k},${it % k}" }}\n")
                }
            }
            val pxmm = meta.getValue("imagePxPerMm")[0].toFloat()
            report.append("${dir.name} (${ms} ms)\n")
            val names = lines.map { it.name.tag }.toSet() + pyLines.keys
            for (name in names) {
                val kl = lines.firstOrNull { it.name.tag == name }; val pl = pyLines[name]
                if (kl == null || pl == null) { report.append("  $name: kotlin=${kl != null} python=${pl != null}\n"); bad++; continue }
                val (mean, worstEnd, _) = compare(kl.points, pl.second, pxmm)
                report.append("  $name: kotlin ${"%.1f".format(kl.lengthMm)} mm, python ${"%.1f".format(pl.first)} mm, " +
                    "mean gap ${"%.2f".format(mean)} mm, worst end ${"%.1f".format(worstEnd)} mm, pieces ${kl.pieces}, " +
                    "grown ${"%.1f".format(kl.extendedMm)} mm, ends k ${kl.points.first().let { "%.0f,%.0f".format(it.x, it.y) }} " +
                    "${kl.points.last().let { "%.0f,%.0f".format(it.x, it.y) }} py ${pl.second.first().let { "%.0f,%.0f".format(it.x, it.y) }} " +
                    "${pl.second.last().let { "%.0f,%.0f".format(it.x, it.y) }}\n")
                if (mean > 0.5f || worstEnd > 4f) bad++
            }
        }
        println(report)
        File(System.getProperty("java.io.tmpdir"), "line_parity.txt").writeText(report.toString())
        org.junit.Assert.assertTrue(report.toString(), bad == 0)
    }
}
