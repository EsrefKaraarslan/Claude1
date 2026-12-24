package com.turkcedinle.core

/**
 * Türkçenin çalma hızını videodaki konuşmaya göre ayarlar.
 *
 * - Aynı söz Türkçede videodakinden uzun sürüyorsa o oranda hızlanır; böylece her parça
 *   yenisi gelmeden biter ve gecikme birikmez.
 * - Yine de geride kalınmışsa arayı kapatana kadar biraz daha hızlanır.
 * - Konuşan yavaşsa ya da duraklıyorsa günlük konuşma hızında kalır.
 */
class Pace {
    private var ratio = 1f

    /** Videoda [originalMs] süren söz, Türkçede doğal hızda [turkishMs] sürüyor. */
    @Synchronized
    fun onPhrase(originalMs: Long, turkishMs: Long) {
        val now = (turkishMs.toFloat() / originalMs.coerceAtLeast(500)).coerceIn(0.5f, MAX)
        // Tek bir kısa söz hızı zıplatmasın.
        ratio += (now - ratio) * 0.4f
    }

    /** [queuedMs]: doğal hızda çalınsa sırada bekleyen Türkçe sesin süresi. */
    @Synchronized
    fun speedFor(queuedMs: Int): Float {
        val catchUp = 1f + (queuedMs - COMFORTABLE_MS).coerceAtLeast(0) / 1_000f * 0.15f
        val speed = (ratio.coerceAtLeast(EVERYDAY) * catchUp).coerceAtMost(MAX)
        return Math.round(speed * 20) / 20f
    }

    companion object {
        /** Bundan hızlısı anlaşılmaz olmaya başlıyor. */
        const val MAX = 1.8f

        /** Ses motorları yavaş okur (saniyede 5 hece); günlük konuşma bu kadar daha hızlıdır. */
        const val EVERYDAY = 1.15f
        private const val COMFORTABLE_MS = 1_500
    }
}
