package com.turkcedinle

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.turkcedinle.core.Dubbing
import com.turkcedinle.core.GoogleException
import com.turkcedinle.core.Line
import com.turkcedinle.core.Pcm
import com.turkcedinle.core.Problem
import com.turkcedinle.core.Speech
import com.turkcedinle.core.Trouble
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Telefonun kendi Türkçe sesi. Google'ın sesleri tükenince izleme yarıda kalmasın diye son çaredir. */
class PhoneSpeech(
    context: Context,
    /** Motor sesi ancak dosyaya yazabiliyor; dosya okununca silinir. */
    private val folder: File,
    private val note: (String) -> Unit,
) : Dubbing.Reader {
    private val app = context.applicationContext
    private val turn = Mutex()
    private val ends = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()

    /** Üst üste okunamayan söz sayısı. */
    private var failures = 0

    @Volatile
    private var engine: TextToSpeech? = null

    override suspend fun read(lines: List<Line>, give: (Line, ByteArray?) -> Unit) = turn.withLock {
        val tts = engine ?: connect().also { engine = it }
        for (line in lines) {
            val begin = System.nanoTime()
            val sound = say(tts, line.text)
            failures = if (sound != null) 0 else failures + 1
            val seconds = (sound?.size ?: 0) / 2.0 / Speech.SAMPLE_RATE
            note(String.format(Locale.ROOT, "telefon sesi: %.1f sn ses, %.1f sn sürdü", seconds, (System.nanoTime() - begin) / 1e9))
            if (failures >= HOPELESS) throw GoogleException(Trouble(Problem.MODEL_GONE, "telefonun sesi çıkmadı"))
            give(line, sound)
        }
    }

    fun close() {
        engine?.shutdown()
    }

    private suspend fun connect(): TextToSpeech {
        val engines = app.packageManager
            .queryIntentServices(Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE), 0)
            .map { it.serviceInfo.packageName }
        // Google'ın Türkçesi en doğalı; o yoksa Türkçe bilen ilk motor.
        return engines.sortedByDescending { it == GOOGLE }.firstNotNullOfOrNull { connect(it) }
            ?: throw GoogleException(Trouble(Problem.MODEL_GONE, "telefonda Türkçe ses yok: $engines"))
    }

    private suspend fun connect(name: String): TextToSpeech? {
        val ready = CompletableDeferred<Int>()
        val tts = TextToSpeech(app, { ready.complete(it) }, name)
        var usable = false
        try {
            val status = withTimeoutOrNull(PATIENCE_MS) { ready.await() }
            usable = status == TextToSpeech.SUCCESS && tts.setLanguage(TURKISH) >= TextToSpeech.LANG_AVAILABLE
            if (!usable) return null
            installed(tts)?.let(tts::setVoice)
            tts.setSpeechRate(RATE)
            tts.setOnUtteranceProgressListener(Listener())
            note("telefon sesi: $name ${tts.voice?.name}")
            return tts
        } finally {
            if (!usable) tts.shutdown()
        }
    }

    /** Yüklü Türkçe ses yoksa null; o zaman motor internetten okur ya da sesi indirir. */
    private fun installed(tts: TextToSpeech): Voice? {
        val voices = tts.voices.orEmpty().filter {
            it.locale.language == TURKISH.language && !it.isNetworkConnectionRequired &&
                TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty()
        }
        return tts.voice?.takeIf { it in voices } ?: voices.maxByOrNull { it.quality }
    }

    private suspend fun say(tts: TextToSpeech, text: String): ByteArray? {
        val id = UUID.randomUUID().toString()
        val file = File(folder, "$id.wav")
        val end = CompletableDeferred<Boolean>()
        ends[id] = end
        try {
            if (tts.synthesizeToFile(text, Bundle(), file, id) != TextToSpeech.SUCCESS) {
                delay(RECONNECT_MS) // Motor kapandıysa Android onu yeniden açıyordur.
                return null
            }
            if (withTimeoutOrNull(PATIENCE_MS) { end.await() } != true) {
                tts.stop() // Takılan söz sonrakileri de bekletmesin.
                return null
            }
            val wav = runCatching { file.readBytes() }.getOrNull() ?: return null
            return Pcm.fromWav(wav, Speech.SAMPLE_RATE)?.let { Pcm.trim(it, Speech.SAMPLE_RATE) }?.takeIf { it.isNotEmpty() }
        } finally {
            ends -= id
            file.delete()
        }
    }

    private inner class Listener : UtteranceProgressListener() {
        override fun onStart(id: String) = Unit

        override fun onDone(id: String) = end(id, true)

        @Deprecated("Android eski sürümlerde bunu çağırıyor")
        override fun onError(id: String) = end(id, false)

        override fun onError(id: String, code: Int) = end(id, false)

        override fun onStop(id: String, interrupted: Boolean) = end(id, false)

        private fun end(id: String, done: Boolean) {
            ends[id]?.complete(done)
        }
    }

    private companion object {
        const val GOOGLE = "com.google.android.tts"
        const val PATIENCE_MS = 30_000L
        const val RECONNECT_MS = 1_000L

        /** Üst üste bu kadar söz okunamazsa video sessizce sürmesin, sorun söylensin. */
        const val HOPELESS = 4

        /** Türkçesi çoğu kez aslından uzun olduğu için ses baştan biraz hızlı istenir. */
        const val RATE = 1.15f
        val TURKISH: Locale = Locale.forLanguageTag("tr-TR")
    }
}
