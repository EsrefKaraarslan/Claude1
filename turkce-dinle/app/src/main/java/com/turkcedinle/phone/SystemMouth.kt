package com.turkcedinle.phone

import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.turkcedinle.core.Mouth
import com.turkcedinle.core.Pcm
import com.turkcedinle.core.Problem
import com.turkcedinle.core.ProblemException
import com.turkcedinle.core.SpeechTrimmer
import java.io.File
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Telefonun kendi Türkçe sesiyle konuşur. Motor sesi hoparlöre değil bize verir; böylece
 * boşluklar kısaltılabilir, hız videoya göre ayarlanabilir ve ses yeniden çevrilmez.
 */
class SystemMouth(context: Context) : Mouth {
    private sealed interface Event {
        class Format(val rate: Int, val encoding: Int, val channels: Int) : Event
        class Sound(val bytes: ByteArray) : Event
        class End(val ok: Boolean) : Event
    }

    private val events = LinkedBlockingQueue<Pair<String, Event>>()
    private val scratch = File(context.cacheDir, "ses.wav")
    private val tts: TextToSpeech
    private var count = 0
    private var failures = 0

    init {
        val engines = context.packageManager
            .queryIntentServices(Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE), 0)
            .map { it.serviceInfo.packageName }
        // Google'ın Türkçesi en doğalı; o yoksa Türkçe bilen ilk motor.
        tts = engines.sortedByDescending { it == GOOGLE }.firstNotNullOfOrNull { connect(context, it) }
            ?: throw ProblemException(Problem.NO_TURKISH_VOICE)
        tts.setOnUtteranceProgressListener(Listener())
    }

    private fun connect(context: Context, engine: String): TextToSpeech? {
        val ready = CountDownLatch(1)
        var status = TextToSpeech.ERROR
        val candidate = TextToSpeech(context, { status = it; ready.countDown() }, engine)
        ready.await(CONNECT_S, TimeUnit.SECONDS)
        if (status == TextToSpeech.SUCCESS && candidate.setLanguage(TURKISH) >= TextToSpeech.LANG_AVAILABLE) {
            bestVoice(candidate)?.let(candidate::setVoice)
            return candidate
        }
        candidate.shutdown()
        return null
    }

    /**
     * İnternete gitmeyen sesler hem beklemeden başlar hem de veri harcamaz. Yüklü Türkçe ses
     * yoksa null; o zaman motor kendi bildiğini yapar (internetten okur, sesi indirmeye başlar).
     */
    private fun bestVoice(tts: TextToSpeech): Voice? {
        val installed = tts.voices.orEmpty().filter {
            it.locale.language == TURKISH.language && !it.isNetworkConnectionRequired &&
                TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty()
        }
        val chosen = tts.voice
        return chosen?.takeIf { it in installed } ?: installed.maxByOrNull { it.quality }
    }

    override fun say(text: String, sink: (ByteArray) -> Unit): Long {
        val ms = synthesize(text, sink)
        failures = if (ms > 0) 0 else failures + 1
        if (failures == TOO_MANY_FAILURES) throw ProblemException(Problem.NO_TURKISH_VOICE)
        return ms
    }

    private fun synthesize(text: String, sink: (ByteArray) -> Unit): Long {
        val id = "${++count}"
        events.clear()
        if (tts.synthesizeToFile(text, Bundle(), scratch, id) != TextToSpeech.SUCCESS) {
            Thread.sleep(RECONNECT_MS) // Motor kapandıysa Android onu yeniden açıyordur.
            return 0
        }
        var format: Event.Format? = null
        var trimmer: SpeechTrimmer? = null
        var samples = 0L
        fun play(sound: ShortArray, rate: Int) {
            if (sound.isEmpty()) return
            samples += sound.size
            sink(Pcm.bytes(Pcm.resample(sound, rate, Pcm.PLAY_RATE)))
        }
        while (true) {
            val next = events.poll(SYNTHESIS_S, TimeUnit.SECONDS)
            if (next == null) {
                tts.stop() // Takılan söz sonrakileri de bekletmesin.
                break
            }
            val (owner, event) = next
            if (owner != id) continue
            when (event) {
                is Event.Format -> {
                    format = event
                    trimmer = SpeechTrimmer(event.rate)
                }

                is Event.Sound -> {
                    val current = format ?: continue
                    play(trimmer!!.add(Pcm.shorts(event.bytes, current.encoding, current.channels)), current.rate)
                }

                is Event.End -> break
            }
        }
        val rate = format?.rate ?: return 0
        play(trimmer!!.finish(), rate)
        scratch.delete()
        return samples * 1_000 / rate
    }

    override fun close() {
        tts.stop()
        tts.shutdown()
        scratch.delete()
    }

    private inner class Listener : UtteranceProgressListener() {
        override fun onStart(id: String) = Unit

        override fun onBeginSynthesis(id: String, rate: Int, encoding: Int, channels: Int) {
            events += id to Event.Format(rate, encoding, channels)
        }

        override fun onAudioAvailable(id: String, audio: ByteArray) {
            events += id to Event.Sound(audio)
        }

        override fun onDone(id: String) {
            events += id to Event.End(ok = true)
        }

        @Deprecated("Android eski sürümlerde bunu çağırıyor")
        override fun onError(id: String) {
            events += id to Event.End(ok = false)
        }

        override fun onError(id: String, code: Int) {
            events += id to Event.End(ok = false)
        }

        override fun onStop(id: String, interrupted: Boolean) {
            events += id to Event.End(ok = false)
        }
    }

    companion object {
        val TURKISH: Locale = Locale.forLanguageTag("tr-TR")
        const val GOOGLE = "com.google.android.tts"
        private const val CONNECT_S = 15L
        private const val SYNTHESIS_S = 15L
        private const val RECONNECT_MS = 1_000L

        /** Üst üste bu kadar söz seslendirilemezse çeviri sessizce sürmesin, sorun söylensin. */
        private const val TOO_MANY_FAILURES = 4

        /**
         * Türkçe sesin çıkıp çıkmadığını dener. Ses yüklü değilse motor onu arka planda indirir;
         * [waitS] saniye boyunca yeniden denenir.
         */
        fun works(context: Context, waitS: Int): Boolean {
            val until = System.nanoTime() + waitS * 1_000_000_000L
            while (true) {
                if (speaks(context)) return true
                if (System.nanoTime() >= until) return false
                Thread.sleep(3_000)
            }
        }

        private fun speaks(context: Context): Boolean = try {
            SystemMouth(context).use { it.say("Merhaba") {} > 0 }
        } catch (_: ProblemException) {
            false // Türkçe bilen motor yok.
        } catch (e: RuntimeException) {
            Log.w("SystemMouth", "ses motoru çalışmadı", e)
            false
        }
    }
}
