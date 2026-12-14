package com.elfali.cekim.quality

import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Checks the rules on landmarks taken from real photos. The fixture is not kept in the repo (hand
 * geometry is personal data); point EL_FIXTURE at a file made by tools/landmark_fixture.py to run it.
 * File format, per hand: "name w h label score", then 21 lines "x y z" (normalized), then 21 world lines.
 * A name such as right_palm_cut says which hand and side it shows and that its fingertips are cut off.
 */
class RealPhotoFixtureTest {

    private fun load(): List<Pair<String, HandPose>> {
        val path = System.getenv("EL_FIXTURE")
        assumeTrue("EL_FIXTURE not set", path != null && File(path).exists())
        val lines = File(path!!).readLines().filter { it.isNotBlank() }
        val out = mutableListOf<Pair<String, HandPose>>()
        var i = 0
        while (i < lines.size) {
            val h = lines[i].trim().split(Regex("\\s+"))
            fun pts(from: Int) = (from until from + 21).map { k ->
                val v = lines[k].trim().split(Regex("\\s+")).map { it.toFloat() }
                P3(v[0], v[1], v[2])
            }
            out += h[0] to HandPose(pts(i + 1), pts(i + 22), h[1].toInt(), h[2].toInt(), h[3], h[4].toFloat())
            i += 43
        }
        return out
    }

    @Test fun realPhotos() {
        for ((name, pose) in load()) {
            val hand = if (name.startsWith("right")) Hand.RIGHT else Hand.LEFT
            val kind = if (name.contains("back")) StepKind.BACK else StepKind.PALM
            val issues = StepRules.evaluate(kind, hand, pose, null)
            val cov = HandGeometry.coverage(pose)
            println(
                "$name: mediapipe=${pose.mpLabel} ${"%.2f".format(pose.mpScore)} tilt=${"%.1f".format(HandGeometry.tiltDeg(pose))} " +
                    "straight=${(0..3).map { "%.2f".format(HandGeometry.straightness(pose, it)) }} fill=${"%.2f".format(cov.fill)} " +
                    "cut=${cov.cut} issues=${issues.map { it.code }}",
            )
            val sideOk = if (kind == StepKind.PALM) HandGeometry.palmFacing(pose, hand) else !HandGeometry.palmFacing(pose, hand)
            assertTrue("$name: wrong side/hand", sideOk)
            if (name.contains("cut")) {
                assertTrue("$name: cut fingertips not caught", HandPart.FINGERTIPS in cov.cut)
                assertTrue(issues.first().code == "kesik")
            }
        }
    }
}
