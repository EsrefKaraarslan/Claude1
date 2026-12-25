package com.turkcedinle.core

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import java.io.ByteArrayOutputStream
import java.util.Locale

/**
 * Türkçe sözleri Google'ın canlı sohbet modellerine okutur; hazır seslerin tersine bunların
 * ücretsiz kullanımda günlük sınırı yok. Model bazen okumak yerine yanıt verebildiği için
 * söylediğinin yazısı sözle karşılaştırılır. Sözler birbirini etkilemesin diye her biri ayrı
 * bağlantıda okunur.
 */
class LiveSpeech(
    private val wsBase: String,
    private val apiKey: String,
    private val http: Lazy<OkHttpClient> = lazy { Translator.defaultHttp() },
    private val patienceMs: Long = 15_000,
    private val models: Models = Models("gemini-4-live", "gemini-3.8-live"),
    private val note: (String) -> Unit = {},
    /** Konuşan kişiye (m1, f1…) uygun sesin adı. */
    private val voice: (speaker: String) -> String,
) : Dubbing.Reader {

    private class Take(val pcm: ByteArray, val likeness: Double)

    /** Ses Türkçeye göre ayarlansın. Google bunu reddederse ayarsız sürdürülür: aksanlı ses, hiç olmamasından iyidir. */
    private var accent = true
    private val sockets = Semaphore(SOCKETS)

    override suspend fun read(lines: List<Line>, give: (Line, ByteArray?) -> Unit) = coroutineScope {
        for (line in lines) launch { give(line, sockets.withPermit { read(line) }) }
    }

    private suspend fun read(line: Line): ByteArray? {
        var best: Take? = null
        repeat(TRIES) {
            val take = models.use { model -> record(line, model) }
            if (best == null || take.likeness > best!!.likeness) best = take
            if (take.likeness >= GOOD) return take.pcm
        }
        return best?.pcm?.takeIf { best!!.likeness >= PASSABLE }
    }

    private suspend fun record(line: Line, model: String): Take {
        val accented = accent
        return try {
            record(line, model, accented)
        } catch (e: GoogleException) {
            note("$model okuyamadı: ${e.trouble.problem} ${e.trouble.reply}")
            if (!accented || e.trouble.problem != Problem.REJECTED) throw e
            record(line, model, false).also { accent = false }
        }
    }

    private suspend fun record(line: Line, model: String, accented: Boolean): Take {
        val begin = System.nanoTime()
        val inbox = Channel<Protocol.Incoming>(Channel.UNLIMITED)
        val request = Request.Builder().url(Protocol.socketUrl(wsBase)).header("x-goog-api-key", apiKey).build()
        val setup = Protocol.readerSetup(model, voice(line.speaker), accented)
        val socket = http.value.newWebSocket(request, Listener(setup, line, inbox))
        try {
            val pcm = ByteArrayOutputStream()
            val said = StringBuilder()
            withTimeoutOrNull(patienceMs) { listen(inbox, line, pcm, said) }
                ?: throw GoogleException(Trouble(Problem.SERVER, "ses gelmedi"))
            val take = Take(Pcm.trim(pcm.toByteArray(), Protocol.OUTPUT_RATE), likeness(line, said, pcm.size()))
            note(
                String.format(
                    Locale.ROOT, "canlı ses: %.1f sn, benzerlik %.2f, %.1f sn sürdü%s",
                    take.pcm.size / 2.0 / Protocol.OUTPUT_RATE, take.likeness, (System.nanoTime() - begin) / 1e9,
                    if (take.likeness < GOOD) ", okunan: $said" else "",
                ),
            )
            return take
        } finally {
            socket.close(NORMAL, null)
        }
    }

    private suspend fun listen(
        inbox: ReceiveChannel<Protocol.Incoming>,
        line: Line,
        pcm: ByteArrayOutputStream,
        said: StringBuilder,
    ) {
        suspend fun take(): Protocol.Incoming {
            val message = inbox.receive()
            message.audio.forEach { pcm.write(it) }
            said.append(message.said)
            return message
        }
        while (true) {
            val message = take()
            if (message.finished) return
            if (message.generated) break
        }
        // Ses tamam. Google sırayı, ses çalınmış olsaydı biteceği anda geri veriyor; o beklenmez.
        // Yazının sonu ise sesten biraz sonra gelebiliyor.
        withTimeoutOrNull(LATE_TEXT_MS) {
            while ((said.isBlank() || likeness(line, said, pcm.size()) < GOOD) && !take().finished) Unit
        }
    }

    private fun likeness(line: Line, said: CharSequence, bytes: Int): Double {
        if (bytes == 0) return 0.0
        if (said.isNotBlank()) return Likeness.of(line.text, said.toString())
        // Yazı hiç gelmediyse sesin uzunluğuna bakılır.
        val pace = line.text.length / (bytes / 2.0 / Protocol.OUTPUT_RATE)
        return if (pace in PACE) 1.0 else 0.0
    }

    private class Listener(
        private val setup: String,
        private val line: Line,
        private val inbox: Channel<Protocol.Incoming>,
    ) : WebSocketListener() {

        override fun onOpen(webSocket: WebSocket, response: Response) {
            webSocket.send(setup)
        }

        override fun onMessage(webSocket: WebSocket, bytes: ByteString) = onMessage(webSocket, bytes.utf8())

        override fun onMessage(webSocket: WebSocket, text: String) {
            val message = runCatching { Protocol.parse(text) }.getOrNull() ?: return
            if (message.ready) webSocket.send(Protocol.line(line.text))
            inbox.trySend(message)
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(NORMAL, null)
            val trouble = ProblemMapper.fromClose(code, reason) ?: Trouble(Problem.SERVER, ProblemMapper.reply(code, reason))
            inbox.close(GoogleException(trouble))
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            val trouble = if (response == null || response.code == 101) {
                Trouble(Problem.NETWORK)
            } else {
                ProblemMapper.fromHttp(response.code, runCatching { response.body?.string() }.getOrNull().orEmpty())
            }
            inbox.close(GoogleException(trouble))
        }
    }

    private companion object {
        const val NORMAL = 1000
        const val TRIES = 2
        const val SOCKETS = 3

        /** Bu kadar benzeyen okuma hemen kabul edilir; ötekiler yeniden denenir. */
        const val GOOD = 0.75

        /** Yeniden denenen sözün en iyisi bundan da az benziyorsa model okumamış, yanıt vermiştir. */
        const val PASSABLE = 0.45
        const val LATE_TEXT_MS = 700L

        /** Okunan bir sözün saniyedeki harf sayısı bu aralıkta olur. */
        val PACE = 6.0..30.0
    }
}
