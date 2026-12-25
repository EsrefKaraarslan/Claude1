package com.turkcedinle.core

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.sqrt

/** Tek istekte art arda okutulan sözleri aralarındaki sessizlikten böler. */
object Pauses {
    /**
     * [lengths], sözlerin harf sayıları. Cümlenin içindeki durak bazen iki sözün arasından uzun
     * olabildiği için yalnız sessizliğin uzunluğuna bakılmaz: her söz, uzunluğuyla orantılı
     * sürmelidir. Ses sözlerle hiç bağdaşmıyorsa null; yalnız bir söz bağdaşmıyorsa onun yerinde null.
     */
    fun split(pcm: ByteArray, rate: Int, lengths: List<Int>): List<ByteArray?>? {
        val voice = Pcm.trim(pcm, rate)
        if (voice.isEmpty()) return null
        if (lengths.size == 1) return listOf(voice)
        val gaps = gaps(voice, rate)
        val cuts = lengths.size - 1
        if (gaps.size < cuts) return null

        val total = voice.size / 2.0 / rate
        val speech = total - gaps.map { it.length }.sortedDescending().take(cuts).sum()
        if (lengths.sum() / speech !in PACE) return null
        val expected = lengths.map { (it + OVERHEAD) * speech / (lengths.sum() + OVERHEAD * lengths.size) }
        fun error(piece: Int, from: Double, to: Double) = abs(ln((to - from).coerceAtLeast(0.01) / expected[piece]))

        // Kesimler beklenen yerlerinin yakınında aranır; uzun seste bu, işi kısaltır.
        val pause = (total - speech) / cuts
        val places = expected.runningReduceIndexed { i, sum, it -> sum + pause + it }
        fun near(cut: Int, gap: Gap) =
            abs(gap.start - places[cut]) < 5 + 0.1 * minOf(places[cut], total - places[cut])

        // cost[j]: şimdiye kadarki sözler j. sessizlikte bitiyorsa en düşük bedel. back: bir önceki kesim.
        var cost = DoubleArray(gaps.size) { j ->
            if (near(0, gaps[j])) error(0, 0.0, gaps[j].start) - gaps[j].worth else NEVER
        }
        val back = ArrayList<IntArray>()
        for (piece in 1 until cuts) {
            val next = DoubleArray(gaps.size) { NEVER }
            val from = IntArray(gaps.size) { -1 }
            for (j in gaps.indices) {
                if (!near(piece, gaps[j])) continue
                for (i in 0 until j) {
                    if (cost[i] == NEVER) continue
                    val sum = cost[i] + error(piece, gaps[i].end, gaps[j].start) - gaps[j].worth
                    if (sum < next[j]) {
                        next[j] = sum
                        from[j] = i
                    }
                }
            }
            back += from
            cost = next
        }
        var at = gaps.indices.filter { cost[it] != NEVER }.minByOrNull { cost[it] + error(cuts, gaps[it].end, total) } ?: return null
        val chosen = IntArray(cuts)
        for (cut in cuts - 1 downTo 0) {
            chosen[cut] = at
            if (cut > 0) at = back[cut - 1][at]
        }

        val pieces = lengths.indices.map { piece ->
            val before = if (piece > 0) gaps[chosen[piece - 1]] else Gap(0.0, 0.0)
            val after = if (piece < cuts) gaps[chosen[piece]] else Gap(total, total)
            if (error(piece, before.end, after.start) > if (lengths[piece] < SHORT) ln(4.0) else ln(3.0)) return@map null
            val from = ((before.start + before.end) / 2 * rate).toInt() * 2
            val to = ((after.start + after.end) / 2 * rate).toInt() * 2
            Pcm.trim(voice.copyOfRange(from, to.coerceAtMost(voice.size)), rate)
        }
        return pieces.takeIf { it.count { piece -> piece == null } <= lengths.size / 4 }
    }

    private class Gap(val start: Double, val end: Double) {
        val length get() = end - start

        /** Uzun sessizliğin iki sözün arası olma olasılığı daha yüksektir. */
        val worth get() = length.coerceAtMost(0.8)
    }

    /** Sesin içindeki sessizlikler; saniye. */
    private fun gaps(pcm: ByteArray, rate: Int): List<Gap> {
        val frame = rate / 50
        val loudness = List(pcm.size / 2 / frame) { f ->
            var sum = 0.0
            for (i in f * frame until (f + 1) * frame) Pcm.sample(pcm, i).let { sum += it.toDouble() * it }
            sqrt(sum / frame)
        }
        val quiet = (loudness.maxOrNull() ?: 0.0) * QUIET
        val gaps = ArrayList<Gap>()
        var since = -1
        for ((f, level) in loudness.withIndex()) {
            if (level < quiet) {
                if (since < 0) since = f
            } else {
                if (since > 0 && f - since >= SHORTEST) gaps += Gap(since / 50.0, f / 50.0)
                since = -1
            }
        }
        return gaps
    }

    /** En gür yerin bu oranda altı sessizliktir. */
    private const val QUIET = 0.02

    /** 20 milisaniyelik parça sayısı. Bazen iki sözün arasında neredeyse hiç durulmuyor. */
    private const val SHORTEST = 2

    /** Saniyede okunabilecek harf sayısı. */
    private val PACE = 8.0..30.0
    private const val NEVER = Double.MAX_VALUE

    /** Sözün uzunluğundan bağımsız süresinin harf karşılığı. */
    private const val OVERHEAD = 4

    /** Bundan kısa sözlerin süresi harf sayısından pek kestirilemez. */
    private const val SHORT = 20
}
