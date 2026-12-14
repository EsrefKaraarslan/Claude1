package com.elfali.cekim.quality

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeometryTest {

    @Test fun rightPalmIsRecognisedFromThumbSide() {
        val p = SyntheticHand.pose()
        assertTrue(HandGeometry.chirality(p) < 0)
        assertTrue(HandGeometry.palmFacing(p, Hand.RIGHT))
        assertFalse(HandGeometry.palmFacing(p, Hand.LEFT))
    }

    @Test fun mirroredHandIsLeftPalmOrRightBack() {
        val p = SyntheticHand.pose(mirror = true)
        assertTrue(HandGeometry.palmFacing(p, Hand.LEFT))
        assertFalse(HandGeometry.palmFacing(p, Hand.RIGHT))
    }

    @Test fun chiralityDoesNotDependOnRotationInTheImage() {
        val p = SyntheticHand.pose()
        // Turn the picture 90° (a rotation, not a mirror): fingers now point to the left.
        val turned = HandPose(p.image.map { P3(it.y, 1f - it.x, it.z) }, p.world, p.frameH, p.frameW)
        assertTrue(HandGeometry.palmFacing(turned, Hand.RIGHT))
        // A mirror flips it.
        val mirrored = HandPose(p.image.map { P3(1f - it.x, it.y, it.z) }, p.world, p.frameW, p.frameH)
        assertFalse(HandGeometry.palmFacing(mirrored, Hand.RIGHT))
    }

    @Test fun flatPalmHasNoTilt() {
        assertEquals(0f, HandGeometry.tiltDeg(SyntheticHand.pose()), 0.5f)
    }

    @Test fun tiltFollowsRotationAboutTheLongAxis() {
        assertEquals(25f, HandGeometry.tiltDeg(SyntheticHand.pose(tiltDeg = 25f)), 3f)
        assertEquals(70f, HandGeometry.tiltDeg(SyntheticHand.pose(tiltDeg = 70f)), 3f)
    }

    @Test fun straightAndCurledFingers() {
        assertEquals(4, HandGeometry.straightFingerCount(SyntheticHand.pose()))
        assertEquals(1, HandGeometry.straightFingerCount(SyntheticHand.pose(curl = true)))
    }

    @Test fun wholeHandInFrame() {
        val c = HandGeometry.coverage(SyntheticHand.pose())
        assertTrue(c.cut.isEmpty())
        assertTrue("fill ${c.fill}", c.fill > 0.7f)
    }

    @Test fun cutFingertipsAndWristAreNamed() {
        val high = HandGeometry.coverage(SyntheticHand.pose(wy = 800f))
        assertTrue(HandPart.FINGERTIPS in high.cut)
        val low = HandGeometry.coverage(SyntheticHand.pose(wy = 1260f))
        assertTrue(HandPart.WRIST in low.cut)
        val right = HandGeometry.coverage(SyntheticHand.pose(wx = 700f))
        assertTrue(HandPart.THUMB in right.cut)
    }

    @Test fun smallHandHasLowFill() {
        val c = HandGeometry.coverage(SyntheticHand.pose(scale = 20f))
        assertTrue(c.cut.isEmpty())
        assertTrue(c.fill < 0.5f)
    }

    @Test fun thumbBendSign() {
        val p = SyntheticHand.pose()
        val straight = HandGeometry.thumbTipBendDeg(p)
        val w = p.world.toMutableList()
        val ip = w[LM.THUMB_IP]
        val tip = w[LM.THUMB_TIP]
        // Tip pushed toward the palm centre (flexed) and away from it (bent back).
        val towardPalm = P3(-0.01f, 0f, 0f)
        w[LM.THUMB_TIP] = tip + towardPalm
        val flexed = HandGeometry.thumbTipBendDeg(p.copy(world = w.toList()))
        w[LM.THUMB_TIP] = tip - towardPalm
        val back = HandGeometry.thumbTipBendDeg(p.copy(world = w.toList()))
        assertTrue("straight $straight", kotlin.math.abs(straight) < 15f)
        assertTrue("flexed $flexed", flexed > straight)
        assertTrue("back $back", back < straight)
        assertTrue(ip.norm() > 0f)
    }

    @Test fun fingerGapsAreSmallForAClosedHand() {
        val gaps = HandGeometry.fingerGapsDeg(SyntheticHand.pose())
        assertEquals(4, gaps.size)
        assertTrue(gaps.drop(1).all { it < 15f })
    }

    @Test fun motionTracker() {
        val m = MotionTracker(600)
        val p = SyntheticHand.pose()
        for (i in 0..25) m.add(p, i * 33L)
        assertTrue(m.isStable())
        val moving = MotionTracker(600)
        for (i in 0..25) moving.add(SyntheticHand.pose(wx = 400f + i * 8f), i * 33L)
        assertFalse(moving.isStable())
        moving.add(null, 900)
        assertFalse(moving.isStable())
        // Detector jitter of a couple of pixels back and forth still counts as still.
        val jitter = MotionTracker(600)
        for (i in 0..25) jitter.add(SyntheticHand.pose(wx = 480f + if (i % 2 == 0) 2f else -2f), i * 33L)
        assertTrue("drift ${jitter.driftSpeed()}", jitter.isStable())
    }
}
