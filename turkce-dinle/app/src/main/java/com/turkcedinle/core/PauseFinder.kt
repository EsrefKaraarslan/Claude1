package com.turkcedinle.core

import kotlin.math.max
import kotlin.math.sqrt

/**
 * Konuşmadaki araları sesin kendisinden bulur. Tanıyıcı kelimeleri söylendikten biraz sonra
 * verdiği için aralar, kelimelerin zamanına bakınca olduğundan kısa görünür. Arkada müzik
 * varken sessizlik bulunamayabilir; o zaman kelimelerin zamanıyla yetinilir.
 */
class PauseFinder {
    private var loudest = 0f
    private var soundFrames = 0
    private val ended = ArrayDeque<LongRange>()

    /** Şu an süren sessizliğin başladığı an; konuşma varsa null. */
    var quietSinceMs: Long? = null
        private set

    /** 16 kHz, tek kanal ses. [atMs]: başladığı an. */
    fun add(samples: ShortArray, atMs: Long) {
        for (from in 0..samples.size - FRAME step FRAME) {
            val now = atMs + from / SAMPLES_PER_MS
            val level = levelOf(samples, from)
            loudest = max(level, loudest * FADE)
            if (level < loudest * QUIET || level < SILENCE) {
                soundFrames = 0
                if (quietSinceMs == null) quietSinceMs = now
            } else if (++soundFrames == SOUND_FRAMES) {
                // Tek bir çıtırtı sessizliği bitirmez.
                quietSinceMs?.let { ended += it..now - (SOUND_FRAMES - 1) * FRAME_MS }
                quietSinceMs = null
                while (ended.size > KEPT) ended.removeFirst()
            }
        }
    }

    /**
     * [lastMs]'te verilen kelimeyle [nextMs]'teki arasında kalan sessizliğin süresi. Kelime,
     * söylenmeden önce verilmez; bu yüzden ikincisi sessizliğin bitişinden önce olamaz.
     */
    fun between(lastMs: Long, nextMs: Long): Long =
        ended.filter { it.last > lastMs && it.last <= nextMs + FRAME_MS }.maxOfOrNull { it.last - it.first } ?: 0

    private fun levelOf(samples: ShortArray, from: Int): Float {
        var sum = 0f
        for (i in from until from + FRAME) sum += samples[i].toFloat() * samples[i]
        return sqrt(sum / FRAME)
    }

    private companion object {
        const val SAMPLES_PER_MS = 16
        const val FRAME_MS = 20
        const val FRAME = FRAME_MS * SAMPLES_PER_MS
        const val SOUND_FRAMES = 3
        const val KEPT = 60

        /** Son duyulan en yüksek sesin bu kadarından azı sessizliktir (-22 dB). */
        const val QUIET = 0.08f
        const val SILENCE = 20f

        /** En yüksek ses saniyede yarıya iner; videonun sesi kısılınca ölçü çabuk uyar. */
        const val FADE = 0.9862f
    }
}
