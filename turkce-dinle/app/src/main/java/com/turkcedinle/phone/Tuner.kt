package com.turkcedinle.phone

import java.io.File
import kotlin.random.Random

/** Konuşma tanımanın bu telefonda kaç çekirdekle en iyi çalıştığını ölçer. */
object Tuner {
    /** [load]: bir saniyelik sesin kaç saniyede işlendiği. */
    data class Result(val threads: Int, val load: Float)

    fun run(folder: File): Result {
        val few = measure(folder, FEW)
        if (Runtime.getRuntime().availableProcessors() < MANY) return few
        val many = measure(folder, MANY)
        // Fark küçükse az çekirdek yeğlenir: telefon daha az ısınır, videoya da yer kalır.
        return if (many.load < few.load * 0.75f) many else few
    }

    private fun measure(folder: File, threads: Int): Result = SherpaEars(folder, threads).use { ears ->
        val random = Random(1)
        val chunk = ShortArray(1_600) { random.nextInt(-3_000, 3_000).toShort() }
        repeat(WARM_UP) { ears.hear(chunk) }
        val started = System.nanoTime()
        repeat(MEASURED) { ears.hear(chunk) }
        Result(threads, (System.nanoTime() - started) / 1e9f / (MEASURED / 10f))
    }

    private const val FEW = 2
    private const val MANY = 4

    /** 100 ms'lik parça sayıları. */
    private const val WARM_UP = 12
    private const val MEASURED = 34
}
