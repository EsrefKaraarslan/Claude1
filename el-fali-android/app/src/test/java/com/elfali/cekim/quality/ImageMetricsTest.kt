package com.elfali.cekim.quality

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageMetricsTest {
    private val square = listOf(P3(10f, 10f), P3(90f, 10f), P3(90f, 90f), P3(10f, 90f))

    private fun image(f: (Int, Int) -> Int) = Luma(100, 100, IntArray(100 * 100) { f(it % 100, it / 100).coerceIn(0, 255) })

    @Test fun lightComesFromTheBrighterSide() {
        val fromBelow = ImageMetrics.roiStats(image { _, y -> 60 + y }, square)!!
        assertEquals(90f, fromBelow.lightAngleDeg, 2f)
        val fromLeft = ImageMetrics.roiStats(image { x, _ -> 200 - x }, square)!!
        assertEquals(180f, kotlin.math.abs(fromLeft.lightAngleDeg), 2f)
        assertTrue(fromLeft.lightStrength > 20f)
        val flat = ImageMetrics.roiStats(image { _, _ -> 128 }, square)!!
        assertEquals(0f, flat.lightStrength, 0.01f)
    }

    @Test fun lightDifference() {
        val a = ImageMetrics.roiStats(image { _, y -> 60 + y }, square)!!
        val b = ImageMetrics.roiStats(image { x, _ -> 200 - x }, square)!!
        assertEquals(90f, StepRules.lightDifferenceDeg(a, b), 3f)
    }

    @Test fun fineDetailIsSharperThanItsBlur() {
        val sharp = image { x, y -> if ((x / 2 + y / 2) % 2 == 0) 90 else 160 }
        val blurred = Luma(100, 100, IntArray(100 * 100) { i ->
            val x = i % 100; val y = i / 100
            var s = 0; var n = 0
            for (dy in -2..2) for (dx in -2..2) {
                val xx = (x + dx).coerceIn(0, 99); val yy = (y + dy).coerceIn(0, 99)
                s += sharp[xx, yy]; n++
            }
            s / n
        })
        val a = ImageMetrics.roiStats(sharp, square)!!.sharpness
        val b = ImageMetrics.roiStats(blurred, square)!!.sharpness
        assertTrue("$a vs $b", a > 5 * b)
    }

    @Test fun clippingAndMean() {
        val s = ImageMetrics.roiStats(image { x, _ -> if (x < 30) 255 else 100 }, square)!!
        assertEquals(0.25f, s.clippedHigh, 0.03f)
        assertTrue(s.mean > 100f && s.mean < 160f)
    }

    @Test fun tooSmallRegionGivesNull() {
        assertEquals(null, ImageMetrics.roiStats(image { _, _ -> 1 }, listOf(P3(5f, 5f), P3(8f, 5f), P3(8f, 8f))))
        assertNotNull(ImageMetrics.roiStats(image { _, _ -> 1 }, square))
    }

    @Test fun exifMappingRoundTrips() {
        for (r in listOf(0, 90, 180, 270)) {
            val s = ImageMetrics.uprightToStored(0.2f, 0.7f, r)
            val u = ImageMetrics.storedToUpright(s.x, s.y, r)
            assertEquals(0.2f, u.x, 1e-6f); assertEquals(0.7f, u.y, 1e-6f)
        }
    }

    @Test fun exif90PutsStoredTopLeftAtUprightTopRight() {
        // A sensor image stored landscape and shown rotated 90° clockwise.
        val stored = ImageMetrics.uprightToStored(1f, 0f, 90)
        assertEquals(0f, stored.x, 1e-6f); assertEquals(0f, stored.y, 1e-6f)
        val bottomRight = ImageMetrics.storedToUpright(1f, 0f, 90)
        assertEquals(1f, bottomRight.x, 1e-6f); assertEquals(1f, bottomRight.y, 1e-6f)
    }

    @Test fun storedVectorsTurnLikePoints() {
        for (r in listOf(0, 90, 180, 270)) {
            val a = ImageMetrics.storedToUpright(0.2f, 0.3f, r)
            val b = ImageMetrics.storedToUpright(0.5f, 0.1f, r)
            val v = ImageMetrics.storedVectorToUpright(0.3f, -0.2f, r)
            assertEquals(b.x - a.x, v.x, 1e-6f); assertEquals(b.y - a.y, v.y, 1e-6f)
        }
    }

    @Test fun scanlineCoversTheSamePixelsAsPointInPolygon() {
        val poly = listOf(P3(12.3f, 20.7f), P3(70.2f, 8.1f), P3(88.9f, 55.5f), P3(60.4f, 91.2f), P3(30.6f, 80.8f), P3(8.8f, 47.1f))
        var expected = 0
        for (y in 1..98) for (x in 1..98) if (ImageMetrics.inPolygon(x + 0.5f, y + 0.5f, poly)) expected++
        val got = ImageMetrics.roiStats(image { _, _ -> 100 }, poly)!!.pixels
        assertEquals(expected, got)
    }
}
