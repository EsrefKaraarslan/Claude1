package com.turkcedinle.core

import java.io.ByteArrayOutputStream

/**
 * Konuşmadaki uzun durakları kısaltır, sözlere dokunmaz. Durağın ortası atılır; önceki sözün
 * sönen sonu ile sonrakinin hafif başlangıcı yerinde kalır.
 */
class PauseTrimmer(rate: Int) {
    private val partBytes = rate / 100 * 2 // 10 ms
    private val ending = ArrayDeque<ByteArray>()
    private var pauseParts = 0
    private var loudest = 0f

    /** Son eklenen ses, söz sürerken bitti. */
    var endsInSpeech = false
        private set

    /** Sıradaki sesi alır, çalınacak kısmını döndürür. */
    fun add(pcm: ByteArray, longestPauseMs: Int): ByteArray {
        val out = ByteArrayOutputStream(pcm.size + KEEP_END * partBytes)
        for (from in pcm.indices step partBytes) {
            val part = pcm.copyOfRange(from, minOf(from + partBytes, pcm.size))
            val peak = Pcm.peak(part)
            // Sessizlik, konuşanın kendi sesine göredir (-34 dB); kısık konuşan da kesilmez.
            loudest = maxOf(peak.toFloat(), loudest * 0.998f)
            endsInSpeech = peak > maxOf(Pcm.SILENCE_PEAK.toFloat(), loudest / 50)
            pauseParts = if (endsInSpeech) 0 else pauseParts + 1
            if (endsInSpeech || pauseParts <= longestPauseMs / 10 - KEEP_END) {
                ending.forEach { out.write(it, 0, it.size) }
                ending.clear()
                out.write(part, 0, part.size)
            } else {
                ending += part
                if (ending.size > KEEP_END) ending.removeFirst()
            }
        }
        return out.toByteArray()
    }

    private companion object {
        /** Durağın sonundan kalan parça sayısı (90 ms). */
        const val KEEP_END = 9
    }
}
