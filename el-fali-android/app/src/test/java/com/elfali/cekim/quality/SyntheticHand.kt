package com.elfali.cekim.quality

import kotlin.math.cos
import kotlin.math.sin

/**
 * A made-up adult right hand, palm toward the camera, fingers up, in centimetres
 * (x toward the thumb, y toward the fingertips). Not anyone's real hand.
 */
object SyntheticHand {
    val CM = listOf(
        0f to 0f,                                                   // 0 wrist
        2.2f to 1.5f, 3.8f to 3.2f, 4.8f to 5.0f, 5.6f to 6.6f,     // thumb
        2.4f to 9.0f, 2.7f to 12.0f, 2.9f to 14.0f, 3.0f to 15.8f,  // index
        0.5f to 9.4f, 0.5f to 12.8f, 0.5f to 15.0f, 0.5f to 17.0f,  // middle
        -1.4f to 9.0f, -1.6f to 12.0f, -1.7f to 14.1f, -1.8f to 15.9f, // ring
        -3.1f to 8.0f, -3.5f to 10.4f, -3.7f to 12.0f, -3.9f to 13.5f, // little
    )

    /**
     * Builds a pose in a [w]×[h] upright frame. [scale] is pixels per cm, the wrist sits at ([wx], [wy]) px.
     * [mirror] turns it into a left palm (or, equally, the back of a right hand).
     * [tiltDeg] turns the hand about its long axis; [curl] bends index, middle and ring toward the camera.
     */
    fun pose(
        w: Int = 960, h: Int = 1280, scale: Float = 45f, wx: Float = 480f, wy: Float = 1100f,
        mirror: Boolean = false, tiltDeg: Float = 0f, curl: Boolean = false,
    ): HandPose {
        val t = Math.toRadians(tiltDeg.toDouble())
        val pts3 = CM.mapIndexed { i, (x, y) ->
            var px = if (mirror) -x else x
            var py = y
            var pz = 0f
            if (curl && i in 5..16 && (i - 5) % 4 != 0) {
                // A fist-like curl: base bone toward the camera (−z), middle bone back down, tip back toward the palm.
                val base = i - (i - 5) % 4
                fun len(a: Int) = kotlin.math.hypot(CM[a + 1].first - CM[a].first, CM[a + 1].second - CM[a].second)
                val m = CM[base]
                val k = (i - 5) % 4
                val l1 = len(base); val l2 = len(base + 1); val l3 = len(base + 2)
                py = m.second + 0.1f * l1 - (if (k >= 2) l2 else 0f)
                pz = -l1 + (if (k >= 3) l3 else 0f)
            }
            // Rotation about the y axis.
            val rx = (px * cos(t) + pz * sin(t)).toFloat()
            val rz = (-px * sin(t) + pz * cos(t)).toFloat()
            px = rx; pz = rz
            Triple(px, py, pz)
        }
        val image = pts3.map { (x, y, z) -> P3((wx + x * scale) / w, (wy - y * scale) / h, z * scale / w) }
        val world = pts3.map { (x, y, z) -> P3(x / 100f, -y / 100f, z / 100f) }
        return HandPose(image, world, w, h)
    }
}
