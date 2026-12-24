package com.turkcedinle.core

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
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
 * Türkçe sözleri Google'ın canlı sohbet modeline okutur. Ücretsiz kullanımda günlük sınırı
 * olmayan tek Türkçe ses bu. Model bazen okumak yerine yanıt verebildiği için söylediğinin
 * yazısı sözle karşılaştırılır. Sözler birbirini etkilemesin diye her biri ayrı bağlantıda okunur.
 */
class LiveSpeech(
    private val wsBase: String,
    private val apiKey: String,
    private val http: Lazy<OkHttpClient> = lazy { Translator.defaultHttp() },
    private val patienceMs: Long = 15_000,
    private val note: (String) -> Unit = {},
    /** Konuşan kişiye (m1, f1…) uygun sesin adı. */
    private val voice: (speaker: String) -> String,
) : Dubbing.Reader {

    private class Take(val pcm: ByteArray, val likeness: Double)

    override suspend fun read(line: Line): ByteArray? {
        var best: Take? = null
        repeat(TRIES) {
            val take = record(line)
            if (best == null || take.likeness > best!!.likeness) best = take
            if (take.likeness >= GOOD) return take.pcm
        }
        return best?.pcm?.takeIf { best!!.likeness >= PASSABLE }
    }

    private suspend fun record(line: Line): Take {
        val begin = System.nanoTime()
        val inbox = Channel<Protocol.Incoming>(Channel.UNLIMITED)
        val request = Request.Builder().url(Protocol.socketUrl(wsBase)).header("x-goog-api-key", apiKey).build()
        val socket = http.value.newWebSocket(request, Listener(line, inbox))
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

    private inner class Listener(
        private val line: Line,
        private val inbox: Channel<Protocol.Incoming>,
    ) : WebSocketListener() {

        override fun onOpen(webSocket: WebSocket, response: Response) {
            webSocket.send(Protocol.readerSetup(voice(line.speaker)))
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

        /** Bu kadar benzeyen okuma hemen kabul edilir; ötekiler yeniden denenir. */
        const val GOOD = 0.75

        /** Yeniden denenen sözün en iyisi bundan da az benziyorsa model okumamış, yanıt vermiştir. */
        const val PASSABLE = 0.45
        const val LATE_TEXT_MS = 700L

        /** Okunan bir sözün saniyedeki harf sayısı bu aralıkta olur. */
        val PACE = 6.0..30.0
    }
}
