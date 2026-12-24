package com.turkcedinle

import android.media.AudioFormat
import com.turkcedinle.core.Pcm
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class AudioMathTest {

    @Test
    fun `negatif örnekler doğru okunur`() {
        val pcm = byteArrayOf(0x00, 0x80.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0x34, 0x12)
        assertEquals(-32768, Pcm.sample(pcm, 0))
        assertEquals(-1, Pcm.sample(pcm, 1))
        assertEquals(0x1234, Pcm.sample(pcm, 2))
        assertEquals(32768, Pcm.peak(pcm))
    }

    @Test
    fun `seviye göstergesi sınırlar içinde kalır`() {
        assertEquals(0f, Pcm.level(0), 0f)
        assertEquals(1f, Pcm.level(32768), 0f)
        assertTrue(Pcm.level(3276) in 0.55f..0.65f) // -20 dB
    }

    @Test
    fun `48 kHz stereo sesi 16 kHz tek kanala indirir`() {
        val speech = Pcm.stereo48kToMono16k(stereoTone(1_000))
        assertEquals(1_600 * 2, speech.size)
        assertEquals("konuşma bandı korunmalı", 1_000, frequency(speech, 16_000), 15)
        assertTrue(Pcm.peak(speech) > 8_500)

        // 15 kHz, 16 kHz örneklemede 1 kHz gibi duyulur; süzgeç bunu bastırmalı.
        val hiss = Pcm.stereo48kToMono16k(stereoTone(15_000))
        assertTrue("peak=${Pcm.peak(hiss)}", Pcm.peak(hiss) < 1_500)
    }

    @Test
    fun `ses motorunun biçimi 16 bit tek kanala çevrilir`() {
        val samples = shortArrayOf(0, 1_000, -1_000, 32_767, -32_768)
        assertArrayEquals(samples, Pcm.shorts(Pcm.bytes(samples)))
        assertArrayEquals(samples, Pcm.shorts(Pcm.bytes(samples), AudioFormat.ENCODING_PCM_16BIT, 1))
        assertArrayEquals(
            "stereo",
            shortArrayOf(5, 7),
            Pcm.shorts(Pcm.bytes(shortArrayOf(5, 6, 7, 8)), AudioFormat.ENCODING_PCM_16BIT, 2),
        )
        assertArrayEquals(
            "8 bit",
            shortArrayOf(0, -32_768, 32_512),
            Pcm.shorts(byteArrayOf(-128, 0, -1), AudioFormat.ENCODING_PCM_8BIT, 1),
        )
        val floats = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN).putFloat(0f).putFloat(1f).putFloat(-2f).array()
        assertArrayEquals(
            "ondalıklı",
            shortArrayOf(0, 32_767, -32_768),
            Pcm.shorts(floats, AudioFormat.ENCODING_PCM_FLOAT, 1),
        )
    }

    @Test
    fun `örnekleme hızı değişince ses incelip kalınlaşmaz`() {
        val tone = ShortArray(22_050) { (10_000 * sin(2 * PI * 440 * it / 22_050)).toInt().toShort() }
        val out = Pcm.resample(tone, 22_050, 24_000)
        assertEquals(24_000, out.size)
        assertEquals("ton", 440, frequency(Pcm.bytes(out), 24_000), 3)
    }

    @Test
    fun `sesini paylaşmayan uygulama fark edilir`() {
        val detector = BlockedDetector(limitChunks = 5)
        repeat(4) { assertFalse(detector.update(silent = true, othersPlaying = true)) }
        assertTrue(detector.update(silent = true, othersPlaying = true))
        assertFalse("ses gelince uyarı kalkar", detector.update(silent = false, othersPlaying = true))
        repeat(20) { assertFalse("duraklatılmış video uyarı vermez", detector.update(silent = true, othersPlaying = false)) }
    }

    private fun stereoTone(hz: Int): ByteArray {
        val out = ByteArray(4_800 * 4)
        for (i in 0 until 4_800) {
            val v = (10_000 * sin(2 * PI * hz * i / 48_000)).toInt()
            for (c in 0..1) {
                out[i * 4 + c * 2] = v.toByte()
                out[i * 4 + c * 2 + 1] = (v shr 8).toByte()
            }
        }
        return out
    }

    private fun frequency(pcm: ByteArray, rate: Int): Int {
        var crossings = 0
        for (i in 1 until pcm.size / 2) if (Pcm.sample(pcm, i - 1) < 0 && Pcm.sample(pcm, i) >= 0) crossings++
        return crossings * rate / (pcm.size / 2)
    }

    private fun assertEquals(message: String, expected: Int, actual: Int, tolerance: Int) =
        assertTrue("$message: beklenen $expected, gelen $actual", abs(expected - actual) <= tolerance)
}
