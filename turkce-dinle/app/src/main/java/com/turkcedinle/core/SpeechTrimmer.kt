package com.turkcedinle.core

/**
 * Seslendirme motorunun cümlenin başına, sonuna ve virgüllere koyduğu boşlukları kısaltır.
 * Tek başına küçük görünen bu boşluklar her cümlede birikip çeviriyi geride bırakır.
 */
class SpeechTrimmer(rate: Int) {
    private val step = rate / 100 // 10 ms
    private val keepLead = 3
    private val keepInside = 18
    private val keepTail = 9

    private val quiet = ArrayList<ShortArray>()
    private var started = false
    private var rest = ShortArray(0)

    /** Sıradaki sesi alır, çalınacak kısmını döndürür. */
    fun add(samples: ShortArray): ShortArray {
        val all = rest + samples
        val out = ArrayList<ShortArray>()
        var at = 0
        while (at + step <= all.size) {
            val part = all.copyOfRange(at, at + step)
            at += step
            if (part.all { it in -QUIET..QUIET }) {
                quiet += part
                continue
            }
            // Boşluğun ortası atılır; sözün başını ve sonunu saran kısmı kalır.
            val keep = if (started) keepInside else keepLead
            if (quiet.size <= keep) {
                out += quiet
            } else {
                val head = if (started) keep / 2 else 0
                out += quiet.subList(0, head)
                out += quiet.subList(quiet.size - (keep - head), quiet.size)
            }
            quiet.clear()
            started = true
            out += part
        }
        rest = all.copyOfRange(at, all.size)
        return out.join()
    }

    /** Ses bitti; sonda bırakılacak kısa boşluğu verir. */
    fun finish(): ShortArray {
        val tail = if (started) (quiet.take(keepTail) + listOf(rest)).join() else ShortArray(0)
        quiet.clear()
        rest = ShortArray(0)
        started = false
        return tail
    }

    private fun List<ShortArray>.join(): ShortArray {
        val out = ShortArray(sumOf { it.size })
        var at = 0
        for (part in this) {
            part.copyInto(out, at)
            at += part.size
        }
        return out
    }

    private companion object {
        /** Yaklaşık -44 dB. */
        const val QUIET = 200
    }
}
