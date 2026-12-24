package com.turkcedinle

import com.turkcedinle.core.Pace
import com.turkcedinle.core.SpeechTrimmer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class PaceTest {

    @Test
    fun `konuşan yavaşsa günlük konuşma hızında kalır`() {
        val pace = Pace()
        repeat(10) { pace.onPhrase(originalMs = 4_000, turkishMs = 3_000) }
        assertEquals(Pace.EVERYDAY, pace.speedFor(0), 0.001f)
        assertEquals(Pace.EVERYDAY, pace.speedFor(1_500), 0.001f)
    }

    @Test
    fun `konuşan hızlıysa aynı oranda hızlanır`() {
        val pace = Pace()
        repeat(10) { pace.onPhrase(originalMs = 3_000, turkishMs = 4_200) }
        assertEquals(1.4f, pace.speedFor(0), 0.051f)
    }

    @Test
    fun `geride kalınca daha da hızlanır ama anlaşılır kalır`() {
        val pace = Pace()
        repeat(10) { pace.onPhrase(originalMs = 3_000, turkishMs = 3_600) }
        val speeds = listOf(0, 3_000, 5_000, 8_000, 30_000).map(pace::speedFor)
        assertEquals(speeds.sorted(), speeds)
        assertTrue(speeds[2] > speeds[0])
        assertEquals(Pace.MAX, speeds.last(), 0f)
    }

    @Test
    fun `tek bir kısa söz hızı zıplatmaz`() {
        val pace = Pace()
        repeat(5) { pace.onPhrase(originalMs = 3_000, turkishMs = 3_000) }
        pace.onPhrase(originalMs = 400, turkishMs = 1_500)
        assertTrue(pace.speedFor(0) <= 1.35f)
    }

    @Test
    fun `cümle başındaki ve sonundaki boşluklar kısalır, söz bozulmaz`() {
        val rate = 24_000
        val word = ShortArray(rate / 2) { (8_000 * sin(2 * PI * 200 * it / rate)).toInt().toShort() }
        val sound = ShortArray(rate / 2) + word + ShortArray(rate / 5 * 3) + word + ShortArray(rate)
        // Motorlar sesi rastgele uzunlukta parçalarla verir; sonuç parçalara bağlı olmamalı.
        val results = listOf(sound.size, 1_000, 777).map { size ->
            val trimmer = SpeechTrimmer(rate)
            var out = ShortArray(0)
            for (from in sound.indices step size) {
                out += trimmer.add(sound.copyOfRange(from, minOf(from + size, sound.size)))
            }
            out + trimmer.finish()
        }
        val length = results[0].size * 1000 / rate
        assertTrue("$length ms", length in 1_250..1_350)
        for (other in results) assertTrue(results[0].contentEquals(other))
        assertEquals("ses kaybolmamalı", sound.count { it > 1_000 }, results[0].count { it > 1_000 })
    }

    @Test
    fun `yalnızca sessizlik gelirse hiçbir şey çalınmaz`() {
        val trimmer = SpeechTrimmer(24_000)
        assertEquals(0, trimmer.add(ShortArray(24_000)).size + trimmer.finish().size)
    }
}
