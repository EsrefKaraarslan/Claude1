package com.turkcedinle.core

import android.media.AudioFormat
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.log10

/** 16 bit little-endian ses üzerinde küçük hesaplar. */
object Pcm {
    /** Bu tepe değerinin altı (yaklaşık -54 dB) sessizlik sayılır. */
    const val SILENCE_PEAK = 64

    /** Videodan alınan sesin örnekleme hızı ve 100 ms'lik parçasının boyu. */
    const val LISTEN_RATE = 16_000
    const val CHUNK_BYTES = LISTEN_RATE / 10 * 2

    /** Türkçe sesin çalındığı örnekleme hızı. */
    const val PLAY_RATE = 24_000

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

    fun shorts(pcm: ByteArray) = ShortArray(pcm.size / 2) { sample(pcm, it).toShort() }

    fun bytes(samples: ShortArray): ByteArray {
        val out = ByteArray(samples.size * 2)
        samples.forEachIndexed { i, v ->
            out[i * 2] = v.toByte()
            out[i * 2 + 1] = (v.toInt() shr 8).toByte()
        }
        return out
    }

    /** Seslendirme motorunun verdiği biçimi 16 bit tek kanala çevirir. */
    fun shorts(raw: ByteArray, encoding: Int, channels: Int): ShortArray {
        val all = when (encoding) {
            AudioFormat.ENCODING_PCM_8BIT -> ShortArray(raw.size) { (((raw[it].toInt() and 0xFF) - 128) shl 8).toShort() }
            AudioFormat.ENCODING_PCM_FLOAT -> {
                val floats = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                ShortArray(floats.remaining()) { (floats.get(it) * 32_767).toInt().coerceIn(-32_768, 32_767).toShort() }
            }

            else -> shorts(raw)
        }
        return if (channels <= 1) all else ShortArray(all.size / channels) { all[it * channels] }
    }

    /** Örnekleme hızını değiştirir. Konuşma için doğrusal ara değer yeterlidir. */
    fun resample(samples: ShortArray, from: Int, to: Int): ShortArray {
        if (from == to || samples.isEmpty()) return samples
        return ShortArray((samples.size.toLong() * to / from).toInt()) {
            val at = it.toDouble() * from / to
            val i = at.toInt().coerceAtMost(samples.size - 1)
            val next = samples[(i + 1).coerceAtMost(samples.size - 1)]
            (samples[i] + (next - samples[i]) * (at - i)).toInt().toShort()
        }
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

    private val WEIGHTS = intArrayOf(1, 2, 3, 2, 1)
    private const val WEIGHT_SUM = 9
}
