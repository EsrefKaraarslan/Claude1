package com.elfali.cekim.quality

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StepRulesTest {
    private val goodLight = RoiStats(5000, 140f, 0f, 0f, 30f, 5f, 0f)

    private fun codes(kind: StepKind, hand: Hand, pose: HandPose?, roi: RoiStats? = goodLight) =
        StepRules.evaluate(kind, hand, pose, roi).filter { it.blocking }.map { it.code }

    @Test fun goodRightPalmPasses() {
        assertEquals(emptyList<String>(), codes(StepKind.PALM, Hand.RIGHT, SyntheticHand.pose()))
    }

    @Test fun noHand() {
        assertEquals(listOf("el_yok"), codes(StepKind.PALM, Hand.RIGHT, null))
    }

    @Test fun wrongSideOrWrongHand() {
        assertTrue("avuc_degil" in codes(StepKind.PALM, Hand.LEFT, SyntheticHand.pose()))
        assertTrue("avuc_degil" in codes(StepKind.PALM, Hand.RIGHT, SyntheticHand.pose(mirror = true)))
    }

    @Test fun backStepWantsTheBack() {
        // The back of a right hand looks like a mirrored right palm.
        assertFalse("sirt_degil" in codes(StepKind.BACK, Hand.RIGHT, SyntheticHand.pose(mirror = true)))
        assertTrue("sirt_degil" in codes(StepKind.BACK, Hand.RIGHT, SyntheticHand.pose()))
    }

    @Test fun cutAndSmall() {
        val cut = StepRules.evaluate(StepKind.PALM, Hand.RIGHT, SyntheticHand.pose(wy = 800f), goodLight)
        assertEquals("kesik", cut.first().code)
        assertTrue(cut.first().message.contains("parmak uçları"))
        assertTrue("kucuk" in codes(StepKind.PALM, Hand.RIGHT, SyntheticHand.pose(scale = 25f)))
    }

    @Test fun tiltAndFingers() {
        assertTrue("egik" in codes(StepKind.PALM, Hand.RIGHT, SyntheticHand.pose(tiltDeg = 40f)))
        val slight = StepRules.evaluate(StepKind.PALM, Hand.RIGHT, SyntheticHand.pose(tiltDeg = 22f), goodLight)
        assertTrue(slight.any { it.code == "egik_hafif" && !it.blocking })
        assertFalse(StepRules.blocking(slight))
        assertTrue("parmak" in codes(StepKind.PALM, Hand.RIGHT, SyntheticHand.pose(curl = true)))
        // A natural pose does not ask for straight fingers.
        assertFalse("parmak" in codes(StepKind.NATURAL, Hand.RIGHT, SyntheticHand.pose(curl = true)))
    }

    @Test fun sideViews() {
        assertTrue("yan_degil" in codes(StepKind.PERCUSSION, Hand.RIGHT, SyntheticHand.pose()))
        assertFalse("yan_degil" in codes(StepKind.PERCUSSION, Hand.RIGHT, SyntheticHand.pose(tiltDeg = 75f)))
        assertFalse("yan_degil" in codes(StepKind.THUMB_SIDE, Hand.RIGHT, SyntheticHand.pose(tiltDeg = -75f)))
    }

    @Test fun light() {
        val p = SyntheticHand.pose()
        assertTrue("karanlik" in codes(StepKind.PALM, Hand.RIGHT, p, goodLight.copy(mean = 40f)))
        assertTrue("parlama" in codes(StepKind.PALM, Hand.RIGHT, p, goodLight.copy(clippedHigh = 0.1f)))
        assertEquals(emptyList<String>(), codes(StepKind.PALM, Hand.RIGHT, p, null))
    }

    @Test fun secondLightMustComeFromElsewhere() {
        val p = SyntheticHand.pose()
        val first = goodLight.copy(lightX = 10f, lightY = 0f)
        val same = goodLight.copy(lightX = 9f, lightY = 2f)
        val turned = goodLight.copy(lightX = 0f, lightY = 10f)
        val diffuse = goodLight.copy(lightX = 1f, lightY = 0.5f)
        fun c(now: RoiStats) = StepRules.evaluate(StepKind.PALM_LIGHT2, Hand.RIGHT, p, now, first).filter { it.blocking }.map { it.code }
        assertTrue("isik_ayni" in c(same))
        assertFalse("isik_ayni" in c(turned))
        assertFalse("isik_ayni" in c(diffuse))
        // Only the second-light step asks for it.
        assertFalse("isik_ayni" in StepRules.evaluate(StepKind.PALM, Hand.RIGHT, p, same, first).map { it.code })
    }
}
