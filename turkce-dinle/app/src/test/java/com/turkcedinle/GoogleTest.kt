package com.turkcedinle

import com.turkcedinle.core.Dubbing
import com.turkcedinle.core.Google
import com.turkcedinle.core.GoogleException
import com.turkcedinle.core.Line
import com.turkcedinle.core.Models
import com.turkcedinle.core.Pcm
import com.turkcedinle.core.Problem
import com.turkcedinle.core.Script
import com.turkcedinle.core.Speech
import com.turkcedinle.core.within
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

    private fun scriptWith(vararg good: String, quick: List<String> = emptyList(), limits: Script.Limits = Script.Limits()) =
        Script(google, "arj7oStGLkU", good.toList(), quick, limits) { "Başlık — Kanal" }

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

    private fun write(part: Dubbing.Part): Pair<List<Line>, Double> = runBlocking {
        val lines = ArrayList<Line>()
        val reached = script.write(part) { lines += it }
        lines to reached
    }

    private fun write(before: List<Line> = emptyList(), last: Boolean = false) =
        write(Dubbing.Part(60.0, 120.0, before, last, ahead = 60.0))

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
    fun `kesilen cümle yine de yazılmışsa okunmaz, baştan yazılır`() {
        server.enqueue(text("60|63|m1|Bir.\n118|119.6|m1|Yarım kalan"))
        assertEquals(listOf("Bir.") to 118.0, write().let { (lines, reached) -> lines.map { it.text } to reached })
        server.enqueue(text("60|63|m1|Bir.\n117.5|119.5|m1|Yarım kalan...\nSTOP|117.5"))
        assertEquals(listOf("Bir.") to 117.5, write().let { (lines, reached) -> lines.map { it.text } to reached })
        server.enqueue(text("60|63|m1|Bir.\n118|119.6|m1|Hoşça kalın."))
        val end = write(last = true)
        assertEquals("video bitiyorsa son söz de verilir", listOf("Bir.", "Hoşça kalın."), end.first.map { it.text })
        assertEquals(120.0, end.second, 0.0)
    }

    @Test
    fun `söz gibi yazılmış STOP okunmaz`() {
        server.enqueue(text("60|63|m1|Bir.\n88|90|m1|İki.\n104.2|116.5|m1|STOP|116.5"))
        assertEquals(listOf("Bir.", "İki.") to 104.2, write().let { (lines, reached) -> lines.map { it.text } to reached })
    }

    private fun asked() = JSONObject(server.takeRequest().body.readUtf8()).let {
        it.getString("model") to it.getJSONArray("input").getJSONObject(0).getJSONObject("processing").getString("end_offset")
    }

    @Test
    fun `vakit darken hızlı model kısa bölüm yazar, vakit varken iyi model bölümün hepsini`() {
        script = scriptWith("iyi", quick = listOf("hızlı"))
        repeat(2) { server.enqueue(text("NONE")) }
        assertEquals(120.0, write(Dubbing.Part(0.0, 300.0, ahead = 0.0)).second, 0.0)
        assertEquals("hızlı" to "120.0s", asked())
        assertEquals(300.0, write(Dubbing.Part(0.0, 300.0, ahead = 60.0)).second, 0.0)
        assertEquals("iyi" to "300.0s", asked())
    }

    @Test
    fun `iyi model gecikirse iş hızlı olana verilir`() {
        script = scriptWith("iyi", "öbürü", quick = listOf("hızlı"), limits = Script.Limits(hurry = 0.0, reserve = 59.7))
        server.enqueue(text("60|63|m1|Geç.\n").setBodyDelay(1, TimeUnit.SECONDS))
        server.enqueue(text("60|63|m1|Hızlı.\n"))
        assertEquals(listOf("Hızlı."), write().first.map { it.text })
        assertEquals("vakit bitince öbür iyi modele de sorulmaz", listOf("iyi", "hızlı"), usedModels(2))
    }

    @Test
    fun `yoğun olan hızlı model bir daha denenir, yine olmazsa iyi model yazar`() {
        script = scriptWith("iyi", quick = listOf("hızlı"))
        val busy = MockResponse().setResponseCode(503).setBody("""{"error":{"code":"service_unavailable","message":"x"}}""")
        repeat(2) { server.enqueue(busy) }
        server.enqueue(text("0|3|m1|Bir.\n"))
        assertEquals(1, write(Dubbing.Part(0.0, 120.0)).first.size)
        assertEquals(listOf("hızlı", "hızlı", "iyi"), usedModels(3))
    }

    @Test
    fun `iki satıra bölünmüş cümle birleştirilir`() {
        server.enqueue(text("60|63.8|f1|On beş yıl öncesine göre\n63.8|65|f1|daha az arkadaşı var.\n66|67|f1|Peki,\n67|68|m1|Neden?\n"))
        val (lines, _) = write()
        assertEquals(listOf("On beş yıl öncesine göre daha az arkadaşı var.", "Peki,", "Neden?"), lines.map { it.text })
        assertEquals(60.0 to 65.0, lines[0].start to lines[0].end)
    }

    @Test
    fun `dakikası geride kalan başlangıç düzeltilir`() {
        server.enqueue(text("01:57.6|02:04.9|m1|Bir.\n01:06.8|02:11.7|m1|İki.\n"))
        val (lines, _) = write(Dubbing.Part(60.0, 360.0, ahead = 60.0))
        assertEquals(listOf(117.6, 126.8), lines.map { it.start })
    }

    @Test
    fun `yanıtı yarıda susan model sonsuza dek beklenmez`() = runBlocking {
        val parts = kotlinx.coroutines.flow.flow {
            emit(1)
            emit(2)
            kotlinx.coroutines.awaitCancellation()
        }
        val seen = ArrayList<Int>()
        val late = runCatching { parts.within(5_000, 100).collect { seen += it } }.exceptionOrNull() as GoogleException
        assertEquals(Problem.SERVER, late.trouble.problem)
        assertEquals(listOf(1, 2), seen)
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

    /** Saniye cinsinden sırayla ses, sessizlik, ses… Başında ve sonunda da biraz sessizlik olur. */
    private fun sound(vararg seconds: Double): ByteArray =
        doubleArrayOf(0.3, *seconds, 0.3).foldIndexed(ByteArray(0)) { i, all, length ->
            all + ByteArray((length * 24_000).toInt() * 2) { if (i % 2 == 1 && it % 2 == 1) (if (it % 4 == 1) 32 else -32) else 0 }
        }

    private fun audio(vararg seconds: Double) =
        delta("type" to "audio", "data" to Base64.getEncoder().encodeToString(sound(*seconds)))

    private fun read(vararg lines: Line, by: Speech = speech): List<Pair<String, Double?>> = runBlocking {
        val given = ArrayList<Pair<String, Double?>>()
        by.read(lines.toList()) { line, pcm -> given += line.text to pcm?.let { Math.round(it.size / 4_800.0) / 10.0 } }
        given
    }

    private val hello = Line(0.0, 1.0, "f1", "Merhaba, hoş geldiniz.")
    private val long = Line(1.0, 4.0, "f1", "Bugün size yıldızların nasıl doğduğunu anlatacağız.")
    private val answer = Line(4.0, 6.0, "m1", "Bunu çok merak ediyorum.")

    @Test
    fun `ses parçaları birleşir, kenardaki sessizlik atılır`() {
        val all = sound(1.0)
        val parts = listOf(all.copyOfRange(0, 30_000), all.copyOfRange(30_000, all.size))
            .map { delta("type" to "audio", "data" to Base64.getEncoder().encodeToString(it)) }
        server.enqueue(reply(*parts.toTypedArray()))
        assertEquals(listOf(hello.text to 1.1), read(hello))
        val body = JSONObject(server.takeRequest().body.readUtf8())
        val config = body.getJSONObject("generation_config").getJSONArray("speech_config").getJSONObject(0)
        assertEquals("Kore", config.getString("voice"))
        assertEquals("audio/l16", body.getJSONObject("response_format").getString("mime_type"))
        assertTrue("ses biraz hızlı istenir", "fast-paced" in body.toString())
    }

    @Test
    fun `aynı kişinin sözleri tek istekte okutulur, ses sözlere bölünür`() {
        server.enqueue(reply(audio(1.4, 0.7, 3.0)))
        assertEquals(listOf(hello.text to 1.5, long.text to 3.1), read(hello, long))
        val content = JSONObject(server.takeRequest().body.readUtf8()).getJSONArray("input").getJSONObject(0).getJSONArray("content")
        assertEquals("${hello.text} <long pause> ${long.text}", content.getJSONObject(0).getString("text"))
        assertEquals(1, content.length())
    }

    @Test
    fun `iki kişinin sözleri tek istekte ayrı seslerle okutulur`() {
        server.enqueue(reply(audio(1.4, 0.7, 1.5)))
        assertEquals(2, read(hello, answer).count { it.second != null })
        val body = JSONObject(server.takeRequest().body.readUtf8())
        val content = body.getJSONArray("input").getJSONObject(0).getJSONArray("content")
        val who = List(2) { content.getJSONObject(it).getJSONArray("annotations").getJSONObject(0).getString("speaker") }
        assertEquals(listOf("f1", "m1"), who)
        assertEquals(answer.text, content.getJSONObject(1).getString("text"))
        val voices = body.getJSONObject("generation_config").getJSONObject("speech_config").getJSONArray("speakers")
        assertEquals(listOf("f1" to "Kore", "m1" to "Charon"), List(2) { voices.getJSONObject(it) }.map { it.getString("speaker") to it.getString("voice") })
    }

    @Test
    fun `iki kişi aynı sesle okunacaksa tek kişi gibi istenir`() {
        server.enqueue(reply(audio(1.4, 0.7, 1.5)))
        assertEquals(2, read(hello, answer, by = Speech(google) { "Kore" }).count { it.second != null })
        val body = JSONObject(server.takeRequest().body.readUtf8())
        assertEquals(1, body.getJSONArray("input").getJSONObject(0).getJSONArray("content").length())
        assertEquals("Kore", body.getJSONObject("generation_config").getJSONArray("speech_config").getJSONObject(0).getString("voice"))
    }

    @Test
    fun `sözlere bölünemeyen ses ikiye ayrılıp yeniden okutulur`() {
        server.enqueue(reply(audio(4.4)))
        server.enqueue(reply(audio(1.4)))
        server.enqueue(reply(audio(3.0)))
        assertEquals(listOf(hello.text to 1.5, long.text to 3.1), read(hello, long))
        assertEquals(3, server.requestCount)
    }

    @Test
    fun `eski ses modeli kendi biçimiyle istenir`() {
        repeat(2) { server.enqueue(reply(audio(1.4, 0.7, 1.5))) }
        val old = Speech(google, Models("gemini-3.1-flash-tts-preview")) { if (it == "f1") "Kore" else "Charon" }
        read(hello, answer, by = old)
        read(hello, answer.copy(speaker = "f1"), by = old)
        val bodies = List(2) { JSONObject(server.takeRequest().body.readUtf8()) }
        assertTrue(bodies.none { it.getJSONObject("response_format").has("mime_type") || "annotations" in it.toString() })
        val texts = bodies.map { it.getJSONArray("input").getJSONObject(0).getJSONArray("content").getJSONObject(0).getString("text") }
        assertEquals("f1: ${hello.text} [long pause]\nm1: ${answer.text}", texts[0])
        assertEquals("${hello.text} [long pause] ${answer.text}", texts[1])
    }

    @Test
    fun `geciken ses beklenmez, söze göre çok uzun süren ses kullanılmaz`() {
        val hasty = Speech(google, Models("bir", "iki"), patienceMs = 300) { "Kore" }
        server.enqueue(reply(audio(1.4)).setBodyDelay(1, TimeUnit.SECONDS))
        server.enqueue(reply(audio(1.4)))
        assertEquals(listOf(hello.text to 1.5), read(hello, by = hasty))
        assertEquals(listOf("bir", "iki"), usedModels(2))
        server.enqueue(reply(audio(9.0)))
        assertEquals(listOf(hello.text to null), read(hello))
    }

    @Test
    fun `bir sesin geri çevirdiğini öbürü okur, ikisi de çevirirse haber verilir`() {
        val two = Speech(google, Models("bir", "iki")) { "Kore" }
        val refusal = event("""{"event_type":"error","error":{"code":"content_blocked","message":"The audio stream could not be completed."}}""")
        server.enqueue(reply(refusal))
        server.enqueue(reply(audio(1.4)))
        assertEquals(listOf(hello.text to 1.5), read(hello, by = two))
        server.enqueue(MockResponse().setResponseCode(400).setBody("""{"error":{"code":"invalid_request","message":"Model tried to generate text"}}"""))
        server.enqueue(reply(refusal))
        val e = assertThrows(GoogleException::class.java) { read(hello, by = two) }
        assertEquals(Problem.BLOCKED, e.trouble.problem)
        assertEquals("geri çeviren ses bırakılmaz", listOf("bir", "iki", "bir", "iki"), usedModels(4))
    }

    @Test
    fun `ses gelmezse söz atlanır`() {
        server.enqueue(reply())
        assertEquals(listOf(hello.text to null), read(hello))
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
        val cut = failure(reply(delta("type" to "text", "text" to "60|63|m1|Bir.\n64|67|m1|İki.\n"), quota))
        assertEquals("kalan modelle sürebilmek için geçici sayılır", false, cut.trouble.problem.fatal)
        assertEquals(1, server.requestCount)
    }

    private fun usedModels(count: Int) = List(count) { JSONObject(server.takeRequest().body.readUtf8()).getString("model") }

    @Test
    fun `vazgeçilince istek de kesilir`() = runBlocking {
        server.enqueue(text("60|63|m1|Bir.\n").setBodyDelay(1, TimeUnit.SECONDS))
        val job = launch(Dispatchers.IO) { script.write(Dubbing.Part(60.0, 120.0, ahead = 60.0)) { } }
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
