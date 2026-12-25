package com.turkcedinle

import com.turkcedinle.core.Dubbing
import com.turkcedinle.core.GoogleException
import com.turkcedinle.core.Likeness
import com.turkcedinle.core.Line
import com.turkcedinle.core.LiveSpeech
import com.turkcedinle.core.Models
import com.turkcedinle.core.Problem
import com.turkcedinle.core.SpareReader
import com.turkcedinle.core.Trouble
import kotlinx.coroutines.runBlocking
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

/** Tek sözü okutur. */
internal suspend fun Dubbing.Reader.one(line: Line): ByteArray? {
    var sound: ByteArray? = null
    read(listOf(line)) { _, pcm -> sound = pcm }
    return sound
}

/** Sözleri canlı bağlantıyla okutmak ve okuyamazsa yedek sese geçmek. */
class LiveSpeechTest {
    private val server = MockWebServer()
    private val asked = java.util.Collections.synchronizedList(ArrayList<String>())
    private val line = Line(0.0, 3.0, "f1", "Peki bunu evde nasıl yaparsınız?")
    private val reader = reader("ilk")

    private fun reader(vararg models: String) =
        LiveSpeech(server.url("").toString().trimEnd('/'), "anahtar", patienceMs = 1_000, models = Models(*models)) {
            if (it.startsWith("f")) "Kore" else "Charon"
        }

    @After
    fun stop() {
        runCatching { server.shutdown() }
    }

    /** Söylenmesi istenen her sözde [act] çalışan bir bağlantı bekler. [refusal], kurulumu reddetme nedeni. */
    private fun connection(refusal: String? = null, act: (WebSocket) -> Unit = {}) {
        server.enqueue(
            MockResponse().withWebSocketUpgrade(object : WebSocketListener() {
                override fun onMessage(webSocket: WebSocket, text: String) {
                    asked += text
                    when {
                        !JSONObject(text).has("setup") -> act(webSocket)
                        refusal != null -> webSocket.close(1007, refusal)
                        else -> webSocket.send("""{"setupComplete":{}}""")
                    }
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    webSocket.close(1000, null)
                }
            }),
        )
    }

    private fun WebSocket.say(vararg said: String, end: String = "turnComplete") {
        val second = ByteArray(48_000) { if (it % 2 == 1) 32 else 0 }
        val data = Base64.getEncoder().encodeToString(second)
        send("""{"serverContent":{"modelTurn":{"parts":[{"inlineData":{"data":"$data"}}]}}}""")
        said.forEach { send("""{"serverContent":{"outputTranscription":{"text":"$it"}}}""") }
        send("""{"serverContent":{"$end":true}}""")
    }

    private fun read(reader: LiveSpeech = this.reader): Double? = runBlocking { reader.one(line) }?.let { it.size / 48_000.0 }

    @Test
    fun `aynen okunan söz kabul edilir`() {
        connection { it.say("Peki bunu evde ", "nasıl yaparsınız") }
        assertEquals(1.0, read()!!, 0.05)
        val setup = asked[0]
        assertTrue(setup, setup.contains("\"voiceName\":\"Kore\""))
        assertTrue(asked[1], asked[1].contains(line.text))
        assertEquals("anahtar", server.takeRequest().getHeader("x-goog-api-key"))
    }

    @Test
    fun `ses üretilince sıranın dönmesi beklenmez, geç gelen yazı da okunur`() {
        connection {
            it.say(end = "generationComplete")
            it.send("""{"serverContent":{"outputTranscription":{"text":"${line.text}"}}}""")
        }
        val begin = System.nanoTime()
        assertEquals(1.0, read()!!, 0.05)
        assertTrue((System.nanoTime() - begin) / 1e9 < 0.9)
    }

    @Test
    fun `yazısı gelmeyen ses, uzunluğu söze uyuyorsa kabul edilir`() {
        connection { it.say() }
        assertEquals(1.0, runBlocking { reader.one(line.copy(text = "On beş harfli bir söz.")) }!!.size / 48_000.0, 0.05)
        repeat(2) { connection { it.say() } }
        assertNull(runBlocking { reader.one(line.copy(text = "Çok uzun bir söz. ".repeat(20))) })
    }

    @Test
    fun `okumak yerine yanıt verirse yeniden denenir`() {
        connection { it.say("Elbette, size hemen yardımcı olayım.") }
        connection { it.say("Peki, bunu evde nasıl yaparsınız?") }
        assertEquals(1.0, read()!!, 0.05)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `iki kez de okumazsa söz okunmamış sayılır`() {
        repeat(2) { connection { it.say("Elbette, size hemen yardımcı olayım.") } }
        assertNull(read())
    }

    @Test
    fun `dil ayarını kabul etmeyen modelden ayarsız okuması istenir`() {
        connection(refusal = "Unsupported language code 'tr'")
        repeat(2) { connection { it.say(line.text) } }
        assertEquals(1.0, read()!!, 0.05)
        assertEquals(1.0, read()!!, 0.05)
        val setups = asked.filter { it.contains("setup") }
        assertEquals(listOf(true, false, false), setups.map { it.contains("languageCode") })
    }

    @Test
    fun `birden çok sözün her biri kendi bağlantısında okunur`() {
        repeat(4) { connection { it.say(line.text) } }
        val given = ArrayList<Double>()
        runBlocking { reader.read(List(4) { line.copy(start = it * 3.0) }) { line, pcm -> given += line.start.takeIf { pcm != null }!! } }
        assertEquals(listOf(0.0, 3.0, 6.0, 9.0), given.sorted())
        assertEquals(4, asked.count { it.contains("setup") })
    }

    @Test
    fun `dolan ya da susan modelin yerine öteki okur`() {
        val reader = reader("ilk", "ikinci")
        connection { it.close(1011, "You exceeded your current quota") }
        connection { it.say(line.text) }
        assertEquals(1.0, read(reader)!!, 0.05)
        connection { }
        connection { it.say(line.text) }
        assertEquals(1.0, read(reader)!!, 0.05)
        val models = asked.filter { it.contains("setup") }.map { JSONObject(it).getJSONObject("setup").getString("model") }
        assertEquals(listOf("models/ilk", "models/ikinci", "models/ilk", "models/ikinci"), models)
    }

    @Test
    fun `Google kapatırsa ya da susarsa nedeni bildirilir`() {
        connection { it.close(1011, "You exceeded your current quota") }
        assertEquals(Problem.QUOTA, assertThrows(GoogleException::class.java) { read() }.trouble.problem)
        connection { }
        assertEquals(Problem.SERVER, assertThrows(GoogleException::class.java) { read() }.trouble.problem)
        server.enqueue(MockResponse().setResponseCode(404))
        assertEquals(Problem.MODEL_GONE, assertThrows(GoogleException::class.java) { read() }.trouble.problem)
    }

    @Test
    fun `benzerlik okumayı yanıttan ayırır`() {
        assertEquals(1.0, Likeness.of("İyi günler, IŞIK!", "iyi günler ışık"), 0.0)
        assertTrue(Likeness.of("Bin dokuz yüz doksan beşte doğdu.", "1995'te doğdu.") > 0.75)
        assertTrue(Likeness.of("Bugün hava nasıl?", "Bugün hava güneşli ve yirmi beş derece olacak.") < 0.6)
        assertTrue(Likeness.of("Neden gökyüzü mavi?", "Işık havada dağılır, bu yüzden öyle görünür.") < 0.45)
        assertTrue("yarısı okunmuşsa yeniden denensin", Likeness.of("Bir iki üç dört. Beş altı yedi sekiz.", "Bir iki üç dört.") < 0.75)
    }

    // --- Yedek ses ---

    private val main = Fake(ByteArray(2))
    private val spare = Fake(ByteArray(4))
    private val phone = Fake(ByteArray(6))
    private var phoneNoticed = 0
    private val all = SpareReader(main, spare, phone) { phoneNoticed++ }

    private class Fake(private val sound: ByteArray) : Dubbing.Reader {
        var failure: GoogleException? = null
        var mute = false
        var calls = 0

        /** Sözleri okunamayan kişi. */
        var deaf = ""
        override suspend fun read(lines: List<Line>, give: (Line, ByteArray?) -> Unit) {
            calls++
            failure?.let { throw it }
            for (line in lines) give(line, sound.takeUnless { mute || line.speaker == deaf })
        }
    }

    private fun size() = runBlocking { all.one(line)?.size }

    private fun failure() = assertThrows(GoogleException::class.java) { size() }

    private val network = GoogleException(Trouble(Problem.NETWORK))
    private val busy = GoogleException(Trouble(Problem.QUOTA))
    private val full = GoogleException(Trouble(Problem.QUOTA_TODAY))
    private val gone = GoogleException(Trouble(Problem.MODEL_GONE))

    @Test
    fun `yedekler yalnız öncekilerin okuyamadığı sözleri okur`() {
        main.deaf = "m2"
        spare.deaf = "m2"
        val given = ArrayList<Pair<String, Int?>>()
        runBlocking { all.read(listOf("m1", "m2", "f1").map { line.copy(speaker = it) }) { line, pcm -> given += line.speaker to pcm?.size } }
        assertEquals(listOf("m1" to 2, "f1" to 2, "m2" to 6), given)
        assertEquals("birkaç söz için uyarı gerekmez", 0, phoneNoticed)
    }

    @Test
    fun `asıl ses okuyamayınca yedek okur, kullanılamayan ses bir daha denenmez`() {
        assertEquals(2, size())
        main.mute = true
        assertEquals(4, size())
        main.failure = network
        assertEquals(4, size())
        main.failure = gone
        assertEquals(4, size())
        main.failure = null
        main.mute = false
        assertEquals(4, size())
        assertEquals(4, main.calls)
        assertEquals(0, phone.calls)
    }

    @Test
    fun `Google'ın sesleri bitince telefon okur, yedek ses arada bir yoklanır`() {
        main.failure = full
        spare.failure = busy
        repeat(5) { assertEquals(6, size()) }
        assertEquals(5, phoneNoticed)
        assertEquals("her söz için yeniden beklenmez", 2, spare.calls)
        spare.failure = null
        assertEquals("düzelince geri dönülür", listOf(6, 6, 6, 4, 4), List(5) { size() })
        spare.failure = full
        repeat(9) { assertEquals(6, size()) }
        assertEquals("bugünlük bittiyse yoklanmaz", 5, spare.calls)
    }

    @Test
    fun `asıl ses birazdan okuyabilecekse telefona geçilmez`() {
        spare.failure = gone
        for (e in listOf(busy, network)) {
            main.failure = e
            assertSame(e, failure())
        }
        main.failure = full
        assertEquals(6, size())
        assertEquals(1, phoneNoticed)
    }

    @Test
    fun `internet yoksa beklenir`() {
        spare.failure = network
        main.mute = true
        assertSame(network, failure())
        main.failure = full
        repeat(2) { assertSame(network, failure()) }
        assertEquals(0, phone.calls)
    }

    @Test
    fun `hiçbiri okuyamayınca doğru sorun bildirilir`() {
        spare.failure = gone
        phone.failure = gone
        main.mute = true
        assertNull("yalnızca bu söz atlansın", size())
        main.failure = full
        assertSame("asıl neden söylensin", full, failure())
    }
}
