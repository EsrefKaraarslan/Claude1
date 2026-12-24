package com.turkcedinle

import com.turkcedinle.core.KeyCheck
import com.turkcedinle.core.Problem
import com.turkcedinle.core.Protocol
import com.turkcedinle.core.Translator
import com.turkcedinle.core.Translator.Status
import com.turkcedinle.core.Trouble
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.ByteString.Companion.encodeUtf8
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/** Google'ın yerine geçen yerel sunucuyla, bağlantının başına gelebilecekleri dener. */
class TranslatorTest {
    private val server = MockWebServer()
    private val statuses = LinkedBlockingQueue<Status>()
    private val heard = LinkedBlockingQueue<ByteArray>()
    private var translator: Translator? = null

    @After
    fun tearDown() {
        translator?.close()
        runCatching { server.shutdown() }
    }

    @Test
    fun `sessizlikte bağlanmaz, ses gelince bağlanır ve hiçbir parçayı kaybetmez`() {
        val google = expectConnection(ready = false)
        val t = start()
        repeat(20) { t.offer(chunk(0), silent = true) }
        assertNull("sessizlikte bağlantı açılmamalı", server.takeRequest(300, TimeUnit.MILLISECONDS))

        for (n in 1..10) t.offer(chunk(n), silent = false)
        val setup = JSONObject(google.nextRaw()).getJSONObject("setup")
        assertEquals("models/${Protocol.MODEL}", setup.getString("model"))
        assertNull("sunucu hazır olmadan ses gönderilmemeli", google.messages.poll(200, TimeUnit.MILLISECONDS))

        google.sendReady()
        for (n in 11..15) t.offer(chunk(n), silent = false)
        val numbers = generateSequence { google.nextChunk() }.take(19).toList()
        assertEquals(List(4) { 0 } + (1..15), numbers) // 4 sessiz ön parça + bütün konuşma, sırayla
    }

    @Test
    fun `anahtar adreste değil başlıkta gider`() {
        expectConnection()
        start().offer(chunk(1), silent = false)
        val request = server.takeRequest(3, TimeUnit.SECONDS)!!
        assertEquals(KEY, request.getHeader("x-goog-api-key"))
        assertFalse(request.path!!.contains(KEY))
    }

    @Test
    fun `Türkçe ses oynatıcıya ulaşır`() {
        val google = expectConnection()
        start().offer(chunk(1), silent = false)
        google.nextRaw()
        val pcm = ByteArray(4_800) { it.toByte() }
        google.sendAudio(pcm)
        assertArrayEquals(pcm, heard.poll(3, TimeUnit.SECONDS))
    }

    @Test
    fun `geçersiz anahtarda durur ve yeniden denemez`() {
        val google = expectConnection(ready = false)
        val t = start()
        t.offer(chunk(1), silent = false)
        google.nextRaw()
        google.socket().close(1007, "API key not valid. Please pass a valid API key.")
        val expected = Trouble(Problem.KEY_INVALID, "1007 API key not valid. Please pass a valid API key.")
        assertEquals(Status.Failed(expected), awaitStatus { it is Status.Failed })
        repeat(5) { t.offer(chunk(2), silent = false) }
        Thread.sleep(200)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `kopunca yeniden bağlanır ve arada söylenenleri gönderir`() {
        val first = expectConnection()
        val second = expectConnection()
        val t = start()
        t.offer(chunk(1), silent = false)
        first.nextRaw()
        assertEquals(1, first.nextChunk())
        first.socket().close(1011, "Internal error encountered.")
        val expected = Trouble(Problem.SERVER, "1011 Internal error encountered.")
        assertEquals(Status.Retrying(expected), awaitStatus { it is Status.Retrying })
        t.offer(chunk(2), silent = false)
        second.nextRaw()
        assertEquals(2, second.nextChunk())
        assertEquals(Status.Live, awaitStatus { it == Status.Live })
    }

    @Test
    fun `sunucu hep reddederse aralık giderek açılır`() {
        repeat(8) {
            server.enqueue(MockResponse().setResponseCode(503))
        }
        val t = start(Translator.Timing(firstRetryMs = 100, maxRetryMs = 60_000))
        t.offer(chunk(1), silent = false)
        Thread.sleep(1_200) // 100 + 200 + 400 = 700 ms'de 4. deneme, 5.'si 1500 ms'de
        assertEquals(4, server.requestCount)
    }

    @Test
    fun `video duraklayınca akışı kapatır, uzun sürerse bağlantıyı da`() {
        val google = expectConnection()
        val again = expectConnection()
        val t = start(Translator.Timing(pauseAfterChunks = 3, closeAfterChunks = 8))
        t.offer(chunk(1), silent = false)
        google.nextRaw()
        assertEquals(1, google.nextChunk())

        repeat(4) { t.offer(chunk(0), silent = true) }
        assertEquals(0, google.nextChunk())
        assertEquals(0, google.nextChunk())
        assertEquals(Protocol.STREAM_END, google.nextRaw())
        assertNull("duraklatılmışken veri harcanmamalı", google.messages.poll(200, TimeUnit.MILLISECONDS))

        t.offer(chunk(2), silent = false) // devam: aynı bağlantıdan
        while (true) if (google.nextChunk() == 2) break
        assertEquals(1, server.requestCount)

        repeat(9) { t.offer(chunk(0), silent = true) }
        assertEquals(1000, google.closed.poll(3, TimeUnit.SECONDS))
        t.offer(chunk(3), silent = false)
        again.nextRaw()
        while (true) if (again.nextChunk() == 3) break
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `60 dakika dolarken yeni oturuma ses karışmadan geçer`() {
        val old = expectConnection()
        val fresh = expectConnection()
        val t = start()
        t.offer(chunk(1), silent = false)
        old.nextRaw()
        assertEquals(1, old.nextChunk())

        old.socket().send("""{"goAway":{"timeLeft":"50s"}}""")
        fresh.nextRaw()
        assertEquals("yarım kalan cümle tamamlatılmalı", Protocol.STREAM_END, old.nextRaw())
        t.offer(chunk(2), silent = false)
        assertEquals("yeni ses yeni oturuma gitmeli", 2, fresh.nextChunk())

        old.sendAudio(ByteArray(100) { 1 })
        assertEquals("eski oturumun son cümlesi çalmalı", 1, heard.poll(3, TimeUnit.SECONDS)!![0].toInt())
        fresh.sendAudio(ByteArray(100) { 2 })
        assertEquals(2, heard.poll(3, TimeUnit.SECONDS)!![0].toInt())
        assertNotNull("eski oturum kapanmalı", old.closed.poll(3, TimeUnit.SECONDS))
    }

    @Test
    fun `anahtar denemesi`() {
        server.start()
        val check = KeyCheck(server.url("").toString().trimEnd('/'))
        server.enqueue(MockResponse().setBody("""{"name":"models/${Protocol.MODEL}"}"""))
        assertNull(check.run(KEY))
        assertEquals("/v1beta/models/${Protocol.MODEL}", server.takeRequest().path)
        server.enqueue(MockResponse().setResponseCode(400).setBody("""{"error":{"message":"API key not valid."}}"""))
        assertEquals(Trouble(Problem.KEY_INVALID, "400 API key not valid."), check.run(KEY))
        for (code in listOf(404, 429, 503)) {
            server.enqueue(MockResponse().setResponseCode(code))
            assertNull("$code anahtarla ilgili değil, kaydı engellememeli", check.run(KEY))
        }
        assertEquals("panodan başka metin gelirse çökmemeli", Trouble(Problem.KEY_INVALID), check.run("bu bir anahtar değil ş"))
        server.shutdown()
        assertEquals(Trouble(Problem.NETWORK), check.run(KEY))
    }

    // --- yardımcılar ---

    private fun start(timing: Translator.Timing = Translator.Timing(firstRetryMs = 50)): Translator {
        val base = server.url("").toString().trimEnd('/')
        return Translator(base, KEY, null, heard::put, statuses::put, timing = timing).also { translator = it }
    }

    private fun awaitStatus(match: (Status) -> Boolean): Status {
        while (true) {
            val next = statuses.poll(3, TimeUnit.SECONDS) ?: error("beklenen durum gelmedi")
            if (match(next)) return next
        }
    }

    /** İlk iki baytı [n] olan 100 ms'lik parça; sıralamayı izlemek için. */
    private fun chunk(n: Int) = ByteArray(Protocol.CHUNK_BYTES).also { it[0] = n.toByte() }

    private fun expectConnection(ready: Boolean = true): FakeGoogle {
        val fake = FakeGoogle(ready)
        server.enqueue(MockResponse().withWebSocketUpgrade(fake))
        return fake
    }

    private class FakeGoogle(private val autoReady: Boolean) : WebSocketListener() {
        val messages = LinkedBlockingQueue<String>()
        val closed = LinkedBlockingQueue<Int>()
        private val sockets = LinkedBlockingQueue<WebSocket>()
        private var socket: WebSocket? = null

        override fun onOpen(webSocket: WebSocket, response: Response) = sockets.put(webSocket)

        override fun onMessage(webSocket: WebSocket, text: String) {
            messages.put(text)
            if (autoReady && text.startsWith("{\"setup\"")) webSocket.send(READY)
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            closed.put(code)
            webSocket.close(1000, null)
        }

        fun socket(): WebSocket = socket ?: sockets.poll(3, TimeUnit.SECONDS)!!.also { socket = it }

        fun sendReady() = socket().send(READY)

        fun sendAudio(pcm: ByteArray) {
            val data = Base64.getEncoder().encodeToString(pcm)
            socket().send("""{"serverContent":{"modelTurn":{"parts":[{"inlineData":{"data":"$data"}}]}}}""")
        }

        fun nextRaw(): String = messages.poll(3, TimeUnit.SECONDS) ?: error("mesaj gelmedi")

        fun nextChunk(): Int {
            val audio = JSONObject(nextRaw()).getJSONObject("realtimeInput").getJSONObject("audio")
            return Base64.getDecoder().decode(audio.getString("data"))[0].toInt()
        }

        private companion object {
            // Gerçek sunucu gibi ikili çerçeveyle.
            val READY = """{"setupComplete":{}}""".encodeUtf8()
        }
    }

    private companion object {
        const val KEY = "deneme-anahtari"
    }
}
