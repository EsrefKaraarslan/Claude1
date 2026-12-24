package com.turkcedinle

import com.turkcedinle.core.PauseTrimmer
import com.turkcedinle.core.Pcm
import com.turkcedinle.core.PlaybackPace
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class PlaybackPaceTest {

    @Test
    fun `geride değilken de biraz hızlı konuşur`() {
        assertEquals(PlaybackPace.NORMAL, PlaybackPace().speedFor(900), 0.001f)
        assertEquals(PlaybackPace.NORMAL, settled(900), 0.001f)
    }

    @Test
    fun `geride kaldıkça hızlanır ama anlaşılır kalır`() {
        val speeds = listOf(1_000, 2_000, 3_000, 4_500, 6_000).map(::settled)
        assertEquals(speeds.sorted().distinct(), speeds)
        assertEquals(PlaybackPace.MAX, settled(60_000), 0.001f)
    }

    @Test
    fun `hız cümlenin ortasında zıplamaz`() {
        val pace = PlaybackPace()
        // Bir süre çok geride kalınıyor, sonra bekleyen ses çalına çalına bitiyor.
        val speeds = (List(100) { 8_000 } + (8_000 downTo 0 step 100)).map(pace::speedFor)
        assertTrue("$speeds", speeds.zipWithNext().all { (a, b) -> abs(a - b) < 0.101f })
        assertEquals(1f, speeds.last(), 0.001f)
    }

    @Test
    fun `uzun Türkçe cümleler üst üste binip geride bırakmaz`() {
        for (ratio in listOf(1f, 1.25f, 1.45f, 1.65f)) {
            val late = lateness(ratio)
            assertTrue("Türkçesi $ratio kat uzunken $late ms geride", late < 3_000)
        }
    }

    @Test
    fun `ses yavaş yavaş gelirse pay bırakır`() {
        val pace = PlaybackPace()
        assertEquals("ses toplu gelirken cümle hemen başlar", 0, pace.headStartMs(40, midWord = false))
        assertTrue(pace.speedFor(500) > 1.1f)
        assertEquals(300, pace.headStartMs(100, midWord = true))
        assertEquals("pay dolana kadar hızlanmaz", 1f, pace.speedFor(500), 0.001f)
        assertTrue("sıradaki cümle biraz birikince başlar", pace.headStartMs(40, midWord = false) in 400..500)
        assertEquals("yeterince ses varsa beklenmez", 0, pace.headStartMs(5_000, midWord = false))
        repeat(20) { assertTrue(pace.headStartMs(0, midWord = true) <= 300) }
        assertTrue("geride kalınca yine hızlanır", List(200) { pace.speedFor(6_000) }.last() > 1.5f)
    }

    @Test
    fun `bırakılan pay ses düzelince unutulur`() {
        val pace = PlaybackPace()
        pace.headStartMs(0, midWord = true)
        repeat(601) { pace.speedFor(900) } // bir dakikalık ses
        assertEquals(0, pace.headStartMs(40, midWord = false))
        assertEquals(PlaybackPace.NORMAL, pace.speedFor(900), 0.001f)
    }

    @Test
    fun `yalnızca uzun duraklar kısalır, sözler olduğu gibi kalır`() {
        val sound = word(500) + silence(1_000) + word(400) + silence(120) + word(300) + silence(800)
        // Google parçaları rastgele uzunlukta gönderir; sonuç buna bağlı olmamalı.
        val results = listOf(sound.size, 9_600, 4_800, 960).map { cut(sound, it, longestPauseMs = 180) }
        results.forEach { assertArrayEquals(results[0], it) }
        val shorter = word(500) + silence(180) + word(400) + silence(120) + word(300) + silence(90)
        assertArrayEquals(shorter, results[0])
        assertArrayEquals("geride değilken dokunulmaz", sound, cut(sound, 4_800, Int.MAX_VALUE))
    }

    @Test
    fun `kısık sesle konuşan kesilmez, hışırtılı durak yine kısalır`() {
        val whisper = word(1_500, loudness = 150)
        assertArrayEquals(whisper, cut(whisper, 4_800, longestPauseMs = 180))
        val hiss = word(300) + word(1_000, loudness = 100) + word(300)
        assertEquals(word(780).size, cut(hiss, 4_800, longestPauseMs = 180).size)
    }

    @Test
    fun `sözün ortasında mı bittiği bilinir`() {
        val trimmer = PauseTrimmer(RATE)
        trimmer.add(word(200), 180)
        assertTrue(trimmer.endsInSpeech)
        trimmer.add(silence(100), 180)
        assertFalse(trimmer.endsInSpeech)
    }

    /** Bekleyen ses uzun süre [waitingMs] kalırsa varılan hız. */
    private fun settled(waitingMs: Int): Float {
        val pace = PlaybackPace()
        return List(300) { pace.speedFor(waitingMs) }.last()
    }

    /**
     * On dakika hiç susmadan konuşuluyor; her dört saniyede bir, konuşulanın Türkçesi topluca geliyor.
     * Yeni gelen cümlenin, öncekiler bitsin diye en çok ne kadar beklediğini döndürür.
     */
    private fun lateness(ratio: Float): Int {
        val pace = PlaybackPace()
        var time = 0f
        var next = 4_000f
        var waiting = 0
        var longest = 0
        while (time < 600_000) {
            if (time >= next) {
                longest = maxOf(longest, waiting)
                waiting += (4_000 * ratio).toInt()
                next += 4_000
            }
            if (waiting < 100) {
                time = next
            } else {
                time += 100 / pace.speedFor(waiting)
                waiting -= 100
            }
        }
        return longest
    }

    private fun cut(sound: ByteArray, size: Int, longestPauseMs: Int): ByteArray {
        val trimmer = PauseTrimmer(RATE)
        return sound.asList().chunked(size)
            .map { trimmer.add(it.toByteArray(), longestPauseMs) }
            .fold(ByteArray(0)) { all, part -> all + part }
    }

    private fun silence(ms: Int) = ByteArray(RATE / 1_000 * ms * 2)

    private fun word(ms: Int, loudness: Int = 8_000): ByteArray {
        val out = silence(ms)
        for (i in 0 until out.size / 2) {
            val v = (loudness * sin(2 * PI * 200 * (i + 0.5) / RATE)).toInt()
            out[i * 2] = v.toByte()
            out[i * 2 + 1] = (v shr 8).toByte()
        }
        return out.also { check(Pcm.peak(it) > loudness * 0.9) }
    }

    private companion object {
        const val RATE = 24_000
    }
}
