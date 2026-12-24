package com.turkcedinle

import com.turkcedinle.core.Ears
import com.turkcedinle.core.Mouth
import com.turkcedinle.core.Pace
import com.turkcedinle.core.Pcm
import com.turkcedinle.core.PhoneTranslator
import com.turkcedinle.core.PhoneTranslator.Line
import com.turkcedinle.core.PhoneTranslator.Status
import com.turkcedinle.core.Speaker
import com.turkcedinle.core.Token
import com.turkcedinle.phone.SherpaEars
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Gerçek konuşma tanıma ve çeviriyle gecikme ölçümü. Sesi canlı akış hızında verir; yalnızca
 * Türkçe sesin süresini taklit eder. Büyük dosyalar gerektirdiği için yalnızca MODEL (model
 * klasörü), SES (16 kHz tek kanal wav), DIL (sesin dili), PAKETLER (dil paketlerinin klasörü)
 * ve SHERPA (sherpa-onnx'in bilgisayar kitaplığı) verilince çalışır.
 *
 * YAVAS verilirse yavaş bir telefon taklit edilir: 0.8, her saniyelik sesin tanınmasının 0,8
 * saniye sürmesi demektir. TAKILMA verilirse tanıma 10 saniyede bir o kadar ms durur.
 */
class LagTest {
    private class RealTimeSpeaker(private val pace: Pace) : Speaker {
        private var left = 0.0
        private var at = System.nanoTime()
        val speeds = ArrayList<Float>()

        override val queuedMs: Int
            @Synchronized get() {
                val now = System.nanoTime()
                left = (left - (now - at) / 1e6 * pace.speedFor(left.toInt())).coerceAtLeast(0.0)
                at = now
                return left.toInt()
            }

        @Synchronized
        override fun play(pcm: ByteArray) {
            left = queuedMs + pcm.size / 48.0
            speeds += pace.speedFor(left.toInt())
        }
    }

    /** Tanımayı yavaşlatır. [load]: bir saniyelik sesi işleme süresi, [stallMs]: 10 saniyede bir duraksama. */
    private class SlowEars(private val ears: Ears, private val load: Double, private val stallMs: Long) : Ears by ears {
        private var chunkMs = 0L
        private var heardMs = 0L
        private var spentNs = 0L

        override fun hear(samples: ShortArray): List<Token>? {
            val started = System.nanoTime()
            val tokens = ears.hear(samples)
            spentNs += System.nanoTime() - started
            chunkMs += samples.size / 16
            if (tokens != null) {
                val stall = if (heardMs / 10_000 != (heardMs + chunkMs) / 10_000) stallMs else 0
                heardMs += chunkMs
                Thread.sleep((chunkMs * load + stall - spentNs / 1e6).toLong().coerceAtLeast(0))
                chunkMs = 0
                spentNs = 0
            }
            return tokens
        }
    }

    @Test
    fun `gerçek konuşmada gecikme küçük kalır`() {
        val model = System.getenv("MODEL").orEmpty()
        val sound = System.getenv("SES").orEmpty()
        val packs = System.getenv("PAKETLER").orEmpty()
        assumeTrue(model.isNotEmpty() && sound.isNotEmpty() && packs.isNotEmpty())
        val samples = Pcm.shorts(File(sound).readBytes().drop(44).toByteArray())

        val pace = Pace()
        val speaker = RealTimeSpeaker(pace)
        val lines = CopyOnWriteArrayList<Line>()
        val statuses = CopyOnWriteArrayList<Status>()
        val translator = PhoneTranslator(
            openEars = {
                val load = System.getenv("YAVAS")?.toDouble() ?: 0.0
                SlowEars(SherpaEars(File(model), threads = 2), load, System.getenv("TAKILMA")?.toLong() ?: 0)
            },
            openInterpreter = {
                DesktopInterpreter(File(packs), System.getenv("DIL") ?: "en")
            },
            openMouth = {
                object : Mouth {
                    // Google'ın Türkçe sesi saniyede yaklaşık 14 harf okur; ilk ses 250 ms'de gelir.
                    override fun say(text: String, sink: (ByteArray) -> Unit): Long {
                        Thread.sleep(250)
                        val ms = text.length * 1_000L / 14
                        sink(ByteArray(ms.toInt() * 48))
                        return ms
                    }

                    override fun close() = Unit
                }
            },
            speaker = speaker,
            pace = pace,
            onStatus = { statuses += it },
            onLine = { lines += it },
        )
        translator.use {
            it.start()
            while (Status.Waiting !in statuses) Thread.sleep(20)
            val started = System.nanoTime()
            for (chunk in 0 until samples.size / 1_600) {
                it.offer(samples.copyOfRange(chunk * 1_600, (chunk + 1) * 1_600), silent = false)
                val aheadMs = (chunk + 1) * 100 - (System.nanoTime() - started) / 1_000_000
                if (aheadMs > 0) Thread.sleep(aheadMs)
            }
            Thread.sleep(2_000)
        }
        lines.forEach { println("   %4.1f sn  %s\n            → %s".format(it.lagMs / 1_000f, it.original, it.turkish)) }
        val lags = lines.map { it.lagMs }.sorted()
        println(
            "GECİKME ${File(sound).name}: ${lines.size} parça, orta ${lags[lags.size / 2]} ms, " +
                "en kötü ${lags.last()} ms, hız ${speaker.speeds.minOrNull()}-${speaker.speeds.maxOrNull()}, $statuses",
        )
        assertTrue(lags[lags.size / 2] < 6_500)
    }
}
