package com.turkcedinle.core

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.log10

/** 16 bit little-endian ses üzerinde küçük hesaplar. */
object Pcm {
    /** Bu tepe değerinin altı (yaklaşık -54 dB) sessizlik sayılır. */
    const val SILENCE_PEAK = 64

    fun sample(pcm: ByteArray, index: Int): Int =
        (pcm[index * 2].toInt() and 0xFF) or (pcm[index * 2 + 1].toInt() shl 8)

    fun peak(pcm: ByteArray): Int {
        var peak = 0
        for (i in 0 until pcm.size / 2) peak = maxOf(peak, abs(sample(pcm, i)))
        return peak
    }

    /** Tepe değerini ekrandaki gösterge için 0..1 aralığına çevirir (-50 dB..0 dB). */
    fun level(peak: Int): Float {
        if (peak <= 0) return 0f
        val db = 20 * log10(peak / 32768f)
        return ((db + 50f) / 50f).coerceIn(0f, 1f)
    }

    /**
     * 48 kHz stereo -> 16 kHz mono. Her üç kareyi bire indirirken, 8 kHz üstünün
     * konuşmaya karışmaması için kısa bir alçak geçiren süzgeç uygular.
     */
    fun stereo48kToMono16k(raw: ByteArray): ByteArray {
        val frames = raw.size / 4
        val mono = IntArray(frames) { (sample(raw, it * 2) + sample(raw, it * 2 + 1)) / 2 }
        val out = ByteArray(frames / 3 * 2)
        for (i in 0 until frames / 3) {
            val center = i * 3 + 1
            var sum = 0
            for (k in WEIGHTS.indices) {
                sum += WEIGHTS[k] * mono[(center + k - WEIGHTS.size / 2).coerceIn(0, frames - 1)]
            }
            val v = (sum / WEIGHT_SUM).coerceIn(-32768, 32767)
            out[i * 2] = v.toByte()
            out[i * 2 + 1] = (v shr 8).toByte()
        }
        return out
    }

    /** Tek kanallı sesin başındaki ve sonundaki sessizliği atar; söz tam zamanında başlasın. */
    fun trim(pcm: ByteArray, sampleRate: Int): ByteArray {
        val count = pcm.size / 2
        val first = (0 until count).firstOrNull { abs(sample(pcm, it)) > QUIET } ?: return ByteArray(0)
        val last = (count - 1 downTo first).first { abs(sample(pcm, it)) > QUIET }
        val from = (first - sampleRate / 50).coerceAtLeast(0) // 20 ms
        val to = (last + sampleRate / 12).coerceAtMost(count) // 80 ms
        return pcm.copyOfRange(from * 2, to * 2)
    }

    /** Tek kanallı 16 bit sese WAV başlığı ekler. */
    fun wav(pcm: ByteArray, sampleRate: Int): ByteArray =
        ByteBuffer.allocate(44 + pcm.size).order(ByteOrder.LITTLE_ENDIAN)
            .put("RIFF".toByteArray()).putInt(36 + pcm.size).put("WAVEfmt ".toByteArray())
            .putInt(16).putShort(1).putShort(1)
            .putInt(sampleRate).putInt(sampleRate * 2).putShort(2).putShort(16)
            .put("data".toByteArray()).putInt(pcm.size).put(pcm)
            .array()

    private const val QUIET = 330 // yaklaşık -40 dB
    private val WEIGHTS = intArrayOf(1, 2, 3, 2, 1)
    private const val WEIGHT_SUM = 9
}
