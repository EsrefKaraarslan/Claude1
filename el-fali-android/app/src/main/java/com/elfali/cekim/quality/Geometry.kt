package com.elfali.cekim.quality

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class P3(val x: Float, val y: Float, val z: Float = 0f) {
    operator fun minus(o: P3) = P3(x - o.x, y - o.y, z - o.z)
    operator fun plus(o: P3) = P3(x + o.x, y + o.y, z + o.z)
    operator fun times(s: Float) = P3(x * s, y * s, z * s)
    fun dot(o: P3) = x * o.x + y * o.y + z * o.z
    fun cross(o: P3) = P3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    fun norm() = sqrt(dot(this))
}

enum class Hand(val tr: String, val fileTag: String) {
    LEFT("Sol", "sol"), RIGHT("Sağ", "sag");

    val other: Hand get() = if (this == LEFT) RIGHT else LEFT
}

/** MediaPipe hand landmark indices. */
object LM {
    const val WRIST = 0
    const val THUMB_CMC = 1
    const val THUMB_MCP = 2
    const val THUMB_IP = 3
    const val THUMB_TIP = 4
    const val INDEX_MCP = 5
    const val MIDDLE_MCP = 9
    const val RING_MCP = 13
    const val PINKY_MCP = 17

    /** MCP, PIP, DIP, TIP for index, middle, ring, little finger. */
    val FINGERS = listOf(
        intArrayOf(5, 6, 7, 8),
        intArrayOf(9, 10, 11, 12),
        intArrayOf(13, 14, 15, 16),
        intArrayOf(17, 18, 19, 20),
    )
    val TIPS = intArrayOf(4, 8, 12, 16, 20)

    val CONNECTIONS = listOf(
        0 to 1, 1 to 2, 2 to 3, 3 to 4,
        0 to 5, 5 to 6, 6 to 7, 7 to 8,
        5 to 9, 9 to 10, 10 to 11, 11 to 12,
        9 to 13, 13 to 14, 14 to 15, 15 to 16,
        13 to 17, 0 to 17, 17 to 18, 18 to 19, 19 to 20,
    )
}

/**
 * One detected hand.
 * [image]: MediaPipe normalized landmarks in the upright frame (x to the right, y down, 0..1).
 * [world]: MediaPipe world landmarks in metres, axes aligned with the image.
 * [frameW]/[frameH]: size of the upright frame in pixels.
 * [mpLabel]/[mpScore]: MediaPipe's own handedness guess, kept only as a record. On rear-camera
 * palm photos it named the true hand, against its documentation, so the app does not rely on it.
 */
data class HandPose(
    val image: List<P3>,
    val world: List<P3>,
    val frameW: Int,
    val frameH: Int,
    val mpLabel: String? = null,
    val mpScore: Float = 0f,
) {
    init {
        require(image.size == 21 && world.size == 21) { "21 landmarks expected" }
    }

    fun px(i: Int) = P3(image[i].x * frameW, image[i].y * frameH)
}

/** How the hand sits in the frame. [margin]: smallest distance of a required point to the frame edge,
 * as a fraction of the frame's short side (negative = outside). [fill]: share of the frame the hand takes. */
data class Coverage(val margin: Float, val fill: Float, val cut: Set<HandPart>)

enum class HandPart(val tr: String) {
    FINGERTIPS("parmak uçları"), THUMB("başparmak"), WRIST("bilek"), PERCUSSION("avucun dış kenarı"),
}

object HandGeometry {

    /**
     * z of (index MCP − wrist) × (little-finger MCP − wrist) in image pixels (y down).
     * In an unmirrored (rear camera) image: negative = right palm or left back, positive = left palm or right back.
     */
    fun chirality(p: HandPose): Float {
        val w = p.px(LM.WRIST)
        val a = p.px(LM.INDEX_MCP) - w
        val b = p.px(LM.PINKY_MCP) - w
        return a.x * b.y - a.y * b.x
    }

    /** True when the palm (not the back) of [expected] faces the camera, assuming the user shows that hand. */
    fun palmFacing(p: HandPose, expected: Hand): Boolean {
        val c = chirality(p)
        return if (expected == Hand.RIGHT) c < 0 else c > 0
    }

    /** Normal of the palm plane from world landmarks; points out of the palm side. */
    fun palmNormal(p: HandPose, hand: Hand): P3 {
        val w = p.world
        val n = (w[LM.INDEX_MCP] - w[LM.WRIST]).cross(w[LM.PINKY_MCP] - w[LM.WRIST])
        val len = n.norm().coerceAtLeast(1e-9f)
        val s = if (hand == Hand.RIGHT) 1f else -1f
        return n * (s / len)
    }

    /** Angle in degrees between the palm plane and the image plane (0 = palm parallel to the phone). */
    fun tiltDeg(p: HandPose): Float {
        val w = p.world
        val n = (w[LM.INDEX_MCP] - w[LM.WRIST]).cross(w[LM.PINKY_MCP] - w[LM.WRIST])
        val len = n.norm()
        if (len < 1e-9f) return 90f
        return Math.toDegrees(acos((abs(n.z) / len).coerceIn(0f, 1f).toDouble())).toFloat()
    }

    /** |MCP→TIP| / (sum of the three bone lengths), 3D. 1 = perfectly straight. */
    fun straightness(p: HandPose, finger: Int): Float {
        val f = LM.FINGERS[finger]
        val w = p.world
        val path = (w[f[1]] - w[f[0]]).norm() + (w[f[2]] - w[f[1]]).norm() + (w[f[3]] - w[f[2]]).norm()
        if (path < 1e-9f) return 0f
        return (w[f[3]] - w[f[0]]).norm() / path
    }

    fun straightFingerCount(p: HandPose, threshold: Float = 0.88f) = (0..3).count { straightness(p, it) >= threshold }

    /** Wrist to middle fingertip, in pixels. */
    fun handLengthPx(p: HandPose) = (p.px(12) - p.px(LM.WRIST)).norm()

    /**
     * Points that must be inside the frame for a whole-hand photo, in pixels, grouped by hand part.
     * Landmarks sit inside the skin, so the outline is extrapolated a little past them.
     */
    fun requiredPoints(p: HandPose): Map<HandPart, List<P3>> {
        fun ext(a: Int, from: Int, k: Float) = p.px(a) + (p.px(a) - p.px(from)) * k
        val tips = listOf(8 to 7, 12 to 11, 16 to 15, 20 to 19).flatMap { (t, d) -> listOf(p.px(t), ext(t, d, 0.6f)) }
        val thumb = listOf(p.px(3), p.px(4), ext(4, 3, 0.6f), ext(LM.THUMB_CMC, LM.PINKY_MCP, 0.12f))
        val wrist = listOf(p.px(LM.WRIST), ext(LM.WRIST, LM.MIDDLE_MCP, 0.30f))
        val side = (p.px(LM.PINKY_MCP) - p.px(LM.INDEX_MCP)) * 0.25f
        val lowSide = (p.px(LM.WRIST) + p.px(LM.PINKY_MCP)) * 0.5f + side
        val percussion = listOf(p.px(LM.PINKY_MCP) + side, lowSide)
        return mapOf(
            HandPart.FINGERTIPS to tips,
            HandPart.THUMB to thumb,
            HandPart.WRIST to wrist,
            HandPart.PERCUSSION to percussion,
        )
    }

    fun coverage(p: HandPose, minMargin: Float = 0.015f): Coverage {
        val shortSide = min(p.frameW, p.frameH).toFloat()
        fun marginOf(q: P3) = min(min(q.x, p.frameW - q.x), min(q.y, p.frameH - q.y)) / shortSide
        val groups = requiredPoints(p)
        var margin = Float.MAX_VALUE
        val cut = mutableSetOf<HandPart>()
        var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        val all = groups.values.flatten() + (0..20).map { p.px(it) }
        for ((part, pts) in groups) {
            val m = pts.minOf { marginOf(it) }
            if (m < minMargin) cut += part
        }
        for (q in all) {
            margin = min(margin, marginOf(q))
            minX = min(minX, q.x); maxX = max(maxX, q.x)
            minY = min(minY, q.y); maxY = max(maxY, q.y)
        }
        val fill = max((maxX - minX) / p.frameW, (maxY - minY) / p.frameH)
        return Coverage(margin, fill, cut)
    }

    /** Palm region (wrist, thumb base, finger bases), shrunk slightly toward its centre. In pixels. */
    fun palmPolygon(p: HandPose, shrink: Float = 0.9f): List<P3> {
        val idx = intArrayOf(LM.WRIST, LM.THUMB_CMC, LM.THUMB_MCP, LM.INDEX_MCP, LM.MIDDLE_MCP, LM.RING_MCP, LM.PINKY_MCP)
        val pts = idx.map { p.px(it) }
        val c = P3(pts.sumOf { it.x.toDouble() }.toFloat() / pts.size, pts.sumOf { it.y.toDouble() }.toFloat() / pts.size)
        return pts.map { c + (it - c) * shrink }
    }

    /** Centre of the palm in normalized upright coordinates. */
    fun palmCenter(p: HandPose): P3 {
        val idx = intArrayOf(LM.WRIST, LM.INDEX_MCP, LM.MIDDLE_MCP, LM.PINKY_MCP)
        return P3(idx.map { p.image[it].x }.average().toFloat(), idx.map { p.image[it].y }.average().toFloat())
    }

    /** Angles in degrees between neighbouring finger directions in the image: thumb–index, index–middle, middle–ring, ring–little. */
    fun fingerGapsDeg(p: HandPose): List<Float> {
        val dirs = listOf(2 to 4, 5 to 8, 9 to 12, 13 to 16, 17 to 20).map { (a, b) -> p.px(b) - p.px(a) }
        return dirs.zipWithNext { u, v -> angleDeg2d(u, v) }
    }

    /**
     * Signed bend of the thumb's top joint (IP), degrees. Positive: tip bent toward the palm.
     * Negative: tip bent back, which palmistry reads as a supple thumb.
     */
    fun thumbTipBendDeg(p: HandPose): Float {
        val w = p.world
        val v1 = w[LM.THUMB_IP] - w[LM.THUMB_MCP]
        val v2 = w[LM.THUMB_TIP] - w[LM.THUMB_IP]
        val l1 = v1.dot(v1).coerceAtLeast(1e-12f)
        val center = (w[LM.WRIST] + w[LM.INDEX_MCP] + w[LM.PINKY_MCP]) * (1f / 3f)
        val d = center - w[LM.THUMB_IP]
        val dPerp = d - v1 * (d.dot(v1) / l1)
        val v2Perp = v2 - v1 * (v2.dot(v1) / l1)
        val ang = angleDeg3d(v1, v2)
        return if (v2Perp.dot(dPerp) >= 0f) ang else -ang
    }

    /** Opening between thumb and index finger, degrees (thumb CMC→tip vs index MCP→tip), 3D. */
    fun thumbIndexOpeningDeg(p: HandPose): Float {
        val w = p.world
        return angleDeg3d(w[LM.THUMB_TIP] - w[LM.THUMB_CMC], w[8] - w[LM.INDEX_MCP])
    }

    fun angleDeg2d(u: P3, v: P3): Float {
        val a = atan2(u.x * v.y - u.y * v.x, u.x * v.x + u.y * v.y)
        return abs(Math.toDegrees(a.toDouble()).toFloat())
    }

    fun angleDeg3d(u: P3, v: P3): Float {
        val nu = u.norm(); val nv = v.norm()
        if (nu < 1e-12f || nv < 1e-12f) return 0f
        return Math.toDegrees(acos((u.dot(v) / (nu * nv)).coerceIn(-1f, 1f).toDouble())).toFloat()
    }
}

/** Tracks how much the hand moves over a short window. */
class MotionTracker(private val windowMs: Long = 600) {
    private data class Sample(val t: Long, val pts: List<P3>, val len: Float)

    private val samples = ArrayDeque<Sample>()

    fun reset() = samples.clear()

    fun add(p: HandPose?, tMs: Long) {
        if (p == null) { samples.clear(); return }
        samples.addLast(Sample(tMs, (0..20).map { p.px(it) }, HandGeometry.handLengthPx(p).coerceAtLeast(1f)))
        while (samples.size > 2 && tMs - samples.first().t > windowMs) samples.removeFirst()
    }

    private fun speeds(): List<Float> = samples.zipWithNext { a, b ->
        val dt = (b.t - a.t).coerceAtLeast(1) / 1000f
        val d = a.pts.indices.sumOf { (b.pts[it] - a.pts[it]).norm().toDouble() }.toFloat() / a.pts.size
        d / b.len / dt
    }

    /** Largest frame-to-frame speed in the window, in hand lengths per second (mean landmark displacement). */
    fun maxSpeed(): Float = speeds().maxOrNull() ?: Float.MAX_VALUE

    /**
     * Net movement across the window, in hand lengths per second: the landmarks averaged over the first and
     * the last third of the window are compared, so detector jitter cancels out while real drift does not.
     */
    fun driftSpeed(): Float {
        if (samples.size < 3) return Float.MAX_VALUE
        val k = (samples.size / 3).coerceAtLeast(1)
        val head = samples.take(k)
        val tail = samples.takeLast(k)
        fun mean(group: List<Sample>, i: Int) = group.fold(P3(0f, 0f)) { acc, s -> acc + s.pts[i] } * (1f / group.size)
        val d = (0..20).sumOf { (mean(tail, it) - mean(head, it)).norm().toDouble() }.toFloat() / 21f
        val dt = (tail.map { it.t }.average() - head.map { it.t }.average()).toFloat().coerceAtLeast(1f) / 1000f
        return d / samples.last().len / dt
    }

    /** Hand held still for most of the window: no net drift and no sudden jump. */
    fun isStable(driftMax: Float = 0.10f, peakMax: Float = 0.6f): Boolean {
        if (samples.size < 3) return false
        val span = samples.last().t - samples.first().t
        return span >= windowMs * 0.8f && driftSpeed() < driftMax && maxSpeed() < peakMax
    }
}
