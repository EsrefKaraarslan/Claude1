package com.elfali.cekim.lines

import com.elfali.cekim.quality.LM
import com.elfali.cekim.quality.P3
import kotlin.math.hypot

/**
 * The palm's own frame, the same as the Python tools (kanonik.py): wrist → middle-finger knuckle points up,
 * left palms are mirrored so the thumb is always on the right, and the scale follows the palm's length
 * L = |wrist − middle MCP|. A square of side [SIDE_L]·L, centred [CENTER_L]·L above the wrist, maps to size×size.
 *
 * [a] is a 2×3 affine (row-major: a0 a1 a2 / a3 a4 a5) from image pixels to canonical pixels.
 */
class CanonicalFrame(val a: FloatArray, val mirrored: Boolean, val palmLenPx: Float, val size: Int) {
    /** Canonical pixels per image pixel. */
    val scale: Float get() = hypot(a[0], a[1])

    fun map(x: Float, y: Float): P3 = P3(a[0] * x + a[1] * y + a[2], a[3] * x + a[4] * y + a[5])

    /** Inverse affine: canonical pixels → image pixels. */
    fun inverse(): FloatArray {
        val det = a[0] * a[4] - a[1] * a[3]
        val i0 = a[4] / det; val i1 = -a[1] / det
        val i3 = -a[3] / det; val i4 = a[0] / det
        return floatArrayOf(i0, i1, -(i0 * a[2] + i1 * a[5]), i3, i4, -(i3 * a[2] + i4 * a[5]))
    }

    fun unmap(x: Float, y: Float): P3 {
        val i = inverse()
        return P3(i[0] * x + i[1] * y + i[2], i[3] * x + i[4] * y + i[5])
    }

    companion object {
        const val SIDE_L = 1.55f
        const val CENTER_L = 0.50f

        /** z of (index MCP − wrist) × (little MCP − wrist) in pixels; > 0 means a left palm (rear camera). */
        fun chirality(px: List<P3>): Float {
            val ax = px[LM.INDEX_MCP].x - px[LM.WRIST].x; val ay = px[LM.INDEX_MCP].y - px[LM.WRIST].y
            val bx = px[LM.PINKY_MCP].x - px[LM.WRIST].x; val by = px[LM.PINKY_MCP].y - px[LM.WRIST].y
            return ax * by - ay * bx
        }

        /** [px]: the 21 landmarks in image pixels. [mirror] null = decide from chirality (left palm → mirror). */
        fun of(px: List<P3>, size: Int = 384, mirror: Boolean? = null): CanonicalFrame {
            val m = mirror ?: (chirality(px) > 0f)
            val p0 = px[LM.WRIST]; val p9 = px[LM.MIDDLE_MCP]
            val vx = p9.x - p0.x; val vy = p9.y - p0.y
            val len = hypot(vx, vy)
            val ux = vx / len; val uy = vy / len
            var rx = -uy; var ry = ux
            if (m) { rx = -rx; ry = -ry }
            val cx = p0.x + CENTER_L * len * ux; val cy = p0.y + CENTER_L * len * uy
            val s = size / (SIDE_L * len)
            val a0 = s * rx; val a1 = s * ry; val a3 = -s * ux; val a4 = -s * uy
            val t0 = size / 2f - (a0 * cx + a1 * cy)
            val t1 = size / 2f - (a3 * cx + a4 * cy)
            return CanonicalFrame(floatArrayOf(a0, a1, t0, a3, a4, t1), m, len, size)
        }
    }
}
