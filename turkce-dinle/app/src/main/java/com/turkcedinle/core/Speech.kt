package com.turkcedinle.core

import kotlinx.coroutines.flow.filter
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.Locale

/**
 * Türkçe sözleri Google'ın hazır sesleriyle okutur. Ücretsiz kullanımda her model günde ancak
 * 10 istek kabul ettiği için art arda gelen sözler tek istekte okutulur, ses sonra sözlere bölünür.
 */
class Speech(
    private val google: Google,
    private val models: Models = Models("gemini-3.8-flash-lite-tts", "gemini-3.8-flash-tts", V31, V25),
    private val patienceMs: Long = 10_000,
    private val note: (String) -> Unit = {},
    /** Konuşan kişiye (m1, f1…) uygun sesin adı. */
    private val voice: (speaker: String) -> String,
) : Dubbing.Reader {

    override suspend fun read(lines: List<Line>, give: (Line, ByteArray?) -> Unit) {
        // Bir sesin geri çevirdiği sözleri öbürü okuyabiliyor.
        val sounds = models.use(passing = Models.BUSY + Problem.BLOCKED) { model ->
            try {
                record(model, lines)
            } catch (e: GoogleException) {
                note("$model okuyamadı: ${e.trouble.problem} ${e.trouble.reply}")
                // İsteğin biçimi hep aynı; kabul edilmemesi sözlerin içeriğindendir, model bırakılmaz.
                throw if (e.trouble.problem == Problem.REJECTED) GoogleException(e.trouble.copy(problem = Problem.BLOCKED)) else e
            }
        }
        if (sounds == null && lines.size > 1) {
            val half = lines.size / 2
            read(lines.take(half), give)
            read(lines.drop(half), give)
        } else {
            lines.forEachIndexed { i, line -> give(line, sounds?.get(i)) }
        }
    }

    /** Sözlerin sesleri; ses sözlere bölünemiyorsa null. */
    private suspend fun record(model: String, lines: List<Line>): List<ByteArray?>? {
        val begin = System.nanoTime()
        val letters = lines.sumOf { it.text.length }
        val pcm = ByteArrayOutputStream()
        // Bu model sesi parça parça değil, hepsi bitince veriyor.
        val firstMs = if (model == V25) patienceMs + letters * 40L else patienceMs
        google.stream(request(model, lines)).filter { it.optString("type") == "audio" }.within(firstMs, patienceMs)
            .collect { pcm.write(Base64.getDecoder().decode(it.getString("data"))) }
        val seconds = pcm.size() / 2.0 / SAMPLE_RATE
        val sounds = if (seconds > lines.size * 3 + letters / 5.0) null else {
            Pauses.split(pcm.toByteArray(), SAMPLE_RATE, lines.map { it.text.length })
        }
        note(
            String.format(
                Locale.ROOT, "hazır ses: %d söz, %d harf, %.1f sn ses, %.1f sn sürdü, %s%s",
                lines.size, letters, seconds, (System.nanoTime() - begin) / 1e9, model,
                if (sounds == null) ", bölünemedi" else sounds.count { it == null }.let { if (it > 0) ", $it söz ayrılamadı" else "" },
            ),
        )
        return sounds
    }

    private fun request(model: String, lines: List<Line>): JSONObject {
        val old = model == V31 || model == V25
        val pause = if (old) " [long pause]" else " <long pause>"
        val texts = lines.mapIndexed { i, line -> if (i < lines.lastIndex) line.text + pause else line.text }
        val speakers = lines.map { it.speaker }.distinct()
        val alike = speakers.distinctBy(voice).size == 1 // Ayarlardan tek ses seçilmiş olabilir.
        val content = JSONArray()
        when {
            alike -> content.put(text(texts.joinToString(" "), old))
            old -> content.put(text(lines.indices.joinToString("\n") { "${lines[it].speaker}: ${texts[it]}" }, true))
            else -> lines.forEachIndexed { i, line -> content.put(text(texts[i], false, line.speaker)) }
        }
        // Dili model kendisi tanıyor.
        val voices: Any = if (alike) {
            JSONArray().put(JSONObject().put("voice", voice(speakers[0])))
        } else {
            JSONObject().put("speakers", JSONArray(speakers.map { JSONObject().put("speaker", it).put("voice", voice(it)) }))
        }
        val format = JSONObject().put("type", "audio")
        if (!old) format.put("mime_type", "audio/l16") // Eskiler bunu kabul etmiyor, zaten böyle veriyor.
        return JSONObject()
            .put("model", model)
            .put("input", JSONArray().put(JSONObject().put("type", "user_input").put("content", content)))
            .put("response_format", format)
            .put("generation_config", JSONObject().put("speech_config", voices))
    }

    /** Eski modeller okuma tarzını ve konuşanı ayrı bir alanda kabul etmiyor. */
    private fun text(text: String, old: Boolean, speaker: String? = null): JSONObject {
        val part = JSONObject().put("type", "text").put("text", text)
        if (old) return part
        val how = JSONObject().put("type", "speech_metadata").put("style", STYLE).putOpt("speaker", speaker)
        return part.put("annotations", JSONArray().put(how))
    }

    companion object {
        const val SAMPLE_RATE = 24_000

        /** Google tek istekte en çok iki kişiyi seslendiriyor. */
        const val MAX_SPEAKERS = 2

        /** Türkçesi çoğu kez aslından uzun olduğu için ses baştan biraz hızlı istenir. */
        private const val STYLE = "fast-paced and natural, like a lively documentary narrator"
        private const val V31 = "gemini-3.1-flash-tts-preview"
        private const val V25 = "gemini-2.5-flash-preview-tts"
    }
}
