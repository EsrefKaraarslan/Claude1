package com.turkcedinle

import com.turkcedinle.core.Mouth
import com.turkcedinle.core.Pace
import com.turkcedinle.core.Pcm
import com.turkcedinle.core.PhoneTranslator
import com.turkcedinle.core.PhoneTranslator.Line
import com.turkcedinle.core.PhoneTranslator.Status
import com.turkcedinle.core.Speaker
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
            openEars = { SherpaEars(File(model), threads = 2) },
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
