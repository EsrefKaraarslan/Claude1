package com.turkcedinle

import com.turkcedinle.core.Google
import com.turkcedinle.core.GoogleException
import com.turkcedinle.core.Line
import com.turkcedinle.core.Models
import com.turkcedinle.core.Pcm
import com.turkcedinle.core.Problem
import com.turkcedinle.core.Script
import com.turkcedinle.core.Speech
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64
import java.util.concurrent.TimeUnit

class GoogleTest {

    private val server = MockWebServer()
    private val google = Google(server.url("/").toString().trimEnd('/'), "anahtar")
    private var script = scriptWith("gemini-helium")
    private val speech = Speech(google) { if (it.startsWith("f")) "Kore" else "Charon" }

    private fun scriptWith(vararg models: String) = Script(google, "arj7oStGLkU", Models(*models)) { "Başlık — Kanal" }

    @After
    fun stop() = server.shutdown()

    private fun event(json: String) = "event: x\ndata: $json\n\n"

    private fun delta(vararg fields: Pair<String, String>) =
        event(JSONObject().put("event_type", "step.delta").put("index", 1).put("delta", JSONObject(fields.toMap())).toString())

    private fun reply(vararg events: String) = MockResponse()
        .setHeader("Content-Type", "text/event-stream")
        .setBody(
            event("""{"event_type":"interaction.created","interaction":{"id":"1"}}""") +
                delta("type" to "thought_signature", "signature" to "x") + events.joinToString("") + "event: done\ndata: [DONE]\n\n",
        )

    private fun text(vararg parts: String) = reply(*parts.map { delta("type" to "text", "text" to it) }.toTypedArray())

    private fun write(before: List<Line> = emptyList()): Pair<List<Line>, Double> = runBlocking {
        val lines = ArrayList<Line>()
        val reached = script.write(60.0, 120.0, before) { lines += it }
        lines to reached
    }

    @Test
    fun `yazı parça parça gelse de sözler ayrılır`() {
        server.enqueue(text("60.4|63", ".1|m1|Merha", "ba.\n63.5|67|f1|Nasıl", "sın? | iyi misin?\n\nboş satır\n", "68|70.5|m1|Son söz."))
        val (lines, reached) = write()
        assertEquals(
            listOf(
                Line(60.4, 63.1, "m1", "Merhaba."),
                Line(63.5, 67.0, "f1", "Nasılsın? | iyi misin?"),
                Line(68.0, 70.5, "m1", "Son söz."),
            ),
            lines,
        )
        assertEquals(120.0, reached, 0.0)
    }

    @Test
    fun `yarım kalan cümle sonraki bölüme bırakılır`() {
        server.enqueue(text("60|63|m1|Bir.\n", "STOP|117.3"))
        assertEquals(117.3, write().second, 0.0)
    }

    @Test
    fun `dakikalı zamanlar anlaşılır, zamanı bölümün başından sayan yanıt düzeltilir`() {
        server.enqueue(text("01:00.4|01:03|m1|Bir.\n1:01:01|1:01:02|m1|Sınırın dışında.\n", "STOP|01:58.5"))
        val (lines, reached) = write()
        assertEquals(listOf(Line(60.4, 63.0, "m1", "Bir.")), lines)
        assertEquals(118.5, reached, 0.0)

        server.enqueue(text("00:00.4|00:03|m1|Bir.\n00:40|00:43|m1|İki.\n", "STOP|00:58"))
        val (shifted, end) = write()
        assertEquals(listOf(60.4, 100.0), shifted.map { it.start })
        assertEquals(118.0, end, 0.0)
    }

    @Test
    fun `istenenden biraz farklı yazılan zamanlar da anlaşılır`() {
        server.enqueue(text("```\n- [01:00,4]|[01:03,2]|m1|Bir.\n 01:05.0 | 01:07.5 | f1 | İki.\n```\n"))
        assertEquals(listOf(Line(60.4, 63.2, "m1", "Bir."), Line(65.0, 67.5, "f1", "İki.")), write().first)
    }

    @Test
    fun `istekte video, aralık ve önceki sözler vardır`() {
        server.enqueue(text("NONE"))
        write(listOf(Line(55.0, 59.0, "f1", "Az önceki söz.")))
        val request = server.takeRequest()
        assertEquals("/v1beta/interactions", request.path)
        assertEquals("anahtar", request.getHeader("x-goog-api-key"))
        val body = JSONObject(request.body.readUtf8())
        val video = body.getJSONArray("input").getJSONObject(0)
        assertEquals("https://www.youtube.com/watch?v=arj7oStGLkU", video.getString("uri"))
        assertEquals("60.0s", video.getJSONObject("processing").getString("start_offset"))
        assertEquals("120.0s", video.getJSONObject("processing").getString("end_offset"))
        val task = body.getJSONArray("input").getJSONObject(1).getString("text")
        assertTrue(task, listOf("Başlık — Kanal", "Az önceki söz.", "from 01:00.0 to 02:00.0").all { it in task })
        assertTrue("talimat boş gitmesin", body.getString("system_instruction").contains("start|end|speaker|Turkish text"))
        assertEquals(true, body.getBoolean("stream"))
        assertEquals(false, body.getBoolean("store"))
    }

    @Test
    fun `ses parçaları birleşir, kenardaki sessizlik atılır`() {
        val quiet = ByteArray(24_000) // yarım saniye
        val loud = ByteArray(48_000) { if (it % 2 == 1) 32 else 0 } // bir saniye
        val all = quiet + loud + quiet
        val parts = listOf(all.copyOfRange(0, 30_000), all.copyOfRange(30_000, all.size))
            .map { delta("type" to "audio", "data" to Base64.getEncoder().encodeToString(it)) }
        server.enqueue(reply(*parts.toTypedArray()))
        val pcm = runBlocking { speech.read(Line(0.0, 1.0, "f1", "Merhaba.")) }!!
        assertEquals(1.1, pcm.size / 48_000.0, 0.01)
        val body = JSONObject(server.takeRequest().body.readUtf8())
        val config = body.getJSONObject("generation_config").getJSONArray("speech_config").getJSONObject(0)
        assertEquals("Kore", config.getString("voice"))
    }

    @Test
    fun `ses gelmezse söz atlanır`() {
        server.enqueue(reply())
        assertEquals(null, runBlocking { speech.read(Line(0.0, 1.0, "m1", "…")) })
    }

    private fun failure(response: MockResponse): GoogleException {
        server.enqueue(response)
        return assertThrows(GoogleException::class.java) { write() }
    }

    @Test
    fun `hatalar türüne göre ayrılır`() {
        fun body(code: String, message: String) = """{"error":{"code":"$code","message":"$message"}}"""
        val minute = failure(MockResponse().setResponseCode(429).setBody(body("rate_limit_exceeded", "Please retry in 12.5s.")))
        assertEquals(Problem.QUOTA, minute.trouble.problem)
        assertEquals(13_000L, minute.retryAfterMs)
        val blocked = failure(reply(event("""{"event_type":"error","error":{"code":"recitation","message":"x"}}""")))
        assertEquals(Problem.BLOCKED, blocked.trouble.problem)
        val busy = failure(MockResponse().setResponseCode(503).setBody(body("service_unavailable", "Overloaded")))
        assertEquals(Problem.SERVER, busy.trouble.problem)
        val late = failure(reply(event("""{"event_type":"error","error":{"code":"api_error","message":"Internal"}}""")))
        assertEquals(Problem.SERVER, late.trouble.problem)
        val cut = failure(text("60|63|m1|Bir.\n").setSocketPolicy(SocketPolicy.DISCONNECT_DURING_RESPONSE_BODY))
        assertEquals(Problem.NETWORK, cut.trouble.problem)
    }

    @Test
    fun `günlük sınırı dolan modelin yerine sıradaki geçer, hepsi dolunca haber verilir`() {
        script = scriptWith("bir", "iki")
        val full = """{"error":{"code":"quota_exceeded","message":"You exceeded your current quota."}}"""
        server.enqueue(MockResponse().setResponseCode(429).setBody(full))
        server.enqueue(text("60|63|m1|Bir.\n"))
        assertEquals(1, write().first.size)
        server.enqueue(text("60|63|m1|İki.\n"))
        assertEquals(1, write().first.size)
        assertEquals("dolan model bir daha denenmez", listOf("bir", "iki", "iki"), usedModels(3))
        assertEquals(Problem.QUOTA_TODAY, failure(MockResponse().setResponseCode(429).setBody(full)).trouble.problem)
    }

    @Test
    fun `yalnız sesi incelemeyi kabul etmeyen model videoyu olduğu gibi inceler`() {
        server.enqueue(MockResponse().setResponseCode(400).setBody("""{"error":{"code":"invalid_request","message":"content_layers"}}"""))
        server.enqueue(text("60|63|m1|Bir.\n"))
        server.enqueue(text("60|63|m1|Bir.\n"))
        repeat(2) { assertEquals(1, write().first.size) }
        val asked = List(3) { "content_layers" in server.takeRequest().body.readUtf8() }
        assertEquals(listOf(true, false, false), asked)
    }

    @Test
    fun `isteği hiç kabul etmeyen model yüzünden öbürüne de görüntü verilmez`() {
        script = scriptWith("bir", "iki")
        repeat(2) { server.enqueue(MockResponse().setResponseCode(400).setBody("""{"error":{"code":"invalid_request","message":"x"}}""")) }
        server.enqueue(text("60|63|m1|Bir.\n"))
        assertEquals(1, write().first.size)
        val asked = List(3) { server.takeRequest().body.readUtf8() }
        assertEquals(listOf("bir" to true, "bir" to false, "iki" to true), asked.map { JSONObject(it).getString("model") to ("content_layers" in it) })
    }

    @Test
    fun `yoğun model o istekte atlanır ama bırakılmaz`() {
        script = scriptWith("bir", "iki")
        val busy = MockResponse().setResponseCode(503).setBody("""{"error":{"code":"service_unavailable","message":"x"}}""")
        server.enqueue(busy)
        server.enqueue(text("60|63|m1|Bir.\n"))
        assertEquals(1, write().first.size)
        server.enqueue(text("60|63|m1|Bir.\n"))
        assertEquals(1, write().first.size)
        assertEquals(listOf("bir", "iki", "bir"), usedModels(3))
    }

    @Test
    fun `yanıt yarıda kesilirse aynı bölüm başka modele baştan yazdırılmaz`() {
        script = scriptWith("bir", "iki")
        val quota = event("""{"event_type":"error","error":{"code":"quota_exceeded","message":"x"}}""")
        val cut = failure(reply(delta("type" to "text", "text" to "60|63|m1|Bir.\n"), quota))
        assertEquals("kalan modelle sürebilmek için geçici sayılır", false, cut.trouble.problem.fatal)
        assertEquals(1, server.requestCount)
    }

    private fun usedModels(count: Int) = List(count) { JSONObject(server.takeRequest().body.readUtf8()).getString("model") }

    @Test
    fun `vazgeçilince istek de kesilir`() = runBlocking {
        server.enqueue(text("60|63|m1|Bir.\n").setBodyDelay(3, TimeUnit.SECONDS))
        val job = launch(Dispatchers.IO) { script.write(60.0, 120.0, emptyList()) { } }
        withContext(Dispatchers.IO) { server.takeRequest() }
        job.cancel()
        withTimeout(1_000) { job.join() }
    }

    @Test
    fun `WAV başlığı doğru yazılır`() {
        val wav = Pcm.wav(ByteArray(480), 24_000)
        assertEquals(524, wav.size)
        assertEquals("RIFF", String(wav, 0, 4))
        assertEquals(480, wav[40].toInt() and 0xFF or (wav[41].toInt() and 0xFF shl 8))
    }
}
