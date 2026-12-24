package com.turkcedinle.core

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/** Videonun Türkçe seslendirme metnini Google'a yazdırır. Google videoyu YouTube linkinden kendisi dinler. */
class Script(
    private val google: Google,
    private val videoId: String,
    private val models: Models = Models(
        "gemini-helium", "gemini-4-hydrogen", "gemini-3.8-flash", "gemini-3.6-flash", "gemini-3.5-flash-lite",
    ),
    private val note: (String) -> Unit = {},
    /** Videonun adı ve kanalı; konuyu baştan bilmek terimlerin doğru çevrilmesine yarar. */
    private val about: () -> String,
) : Dubbing.Writer {
    /**
     * Modele görüntü değil, yalnızca ses ve videonun zamanlı yazısı verilir; böylesi daha hızlı.
     * Bunu kabul etmeyen bir model çıkarsa video olduğu gibi verilir.
     */
    private var soundOnly = true

    override suspend fun write(
        from: Double,
        to: Double,
        before: List<Line>,
        emit: suspend (Line) -> Unit,
    ): Double {
        var count = 0
        return models.use(begun = { count > 0 }) { model ->
            val begin = System.nanoTime()
            fun elapsed() = String.format(Locale.ROOT, "%.1f sn", (System.nanoTime() - begin) / 1e9)
            var reached = to
            var shift: Double? = null
            suspend fun take(raw: String) {
                if (raw.isBlank()) return
                if (count == 0 && shift == null) note("ilk satır ${elapsed()} sonra geldi")
                note(raw.trim())
                val parts = raw.trim().split('|', limit = 4)
                val stop = parts[0] == "STOP"
                val first = seconds(parts.getOrNull(if (stop) 1 else 0)) ?: return
                // Model zamanı videonun değil, kendisine verilen bölümün başından sayıyor olabilir.
                val late = shift ?: (if (first < from - 5) from else 0.0).also { shift = it }
                if (stop) {
                    reached = first + late
                    return
                }
                val end = seconds(parts.getOrNull(1)) ?: return
                val text = parts.getOrNull(3)?.trim().orEmpty()
                if (text.isEmpty() || first + late >= to) return
                count++
                emit(Line(first + late, end + late, parts[2].trim(), text))
            }
            suspend fun ask(soundOnly: Boolean) {
                note("yazı istendi: ${clock(from)}–${clock(to)} $model")
                val text = StringBuilder()
                google.stream(request(model, from, to, before, soundOnly)).collect { delta ->
                    if (delta.optString("type") != "text") return@collect
                    text.append(delta.getString("text"))
                    while (true) {
                        val end = text.indexOf("\n").takeIf { it >= 0 } ?: break
                        take(text.substring(0, end))
                        text.delete(0, end + 1)
                    }
                }
                take(text.toString())
                note("yazı bitti: $count söz, ${elapsed()}, ulaştığı yer ${clock(reached)}, kayma ${shift ?: 0.0}")
            }
            try {
                try {
                    ask(soundOnly)
                } catch (e: GoogleException) {
                    if (e.trouble.problem != Problem.REJECTED || !soundOnly) throw e
                    note("yalnız sesle olmadı: ${e.trouble.reply}")
                    ask(soundOnly = false)
                    soundOnly = false
                }
            } catch (e: GoogleException) {
                note("yazı gelmedi: ${elapsed()}, ${e.trouble.problem} ${e.trouble.reply}")
                throw e
            }
            reached
        }
    }

    private fun request(model: String, from: Double, to: Double, before: List<Line>, soundOnly: Boolean): JSONObject {
        val clip = JSONObject()
            .put("type", "static")
            .put("start_offset", "${from}s")
            .put("end_offset", "${to}s")
        if (soundOnly) clip.put("content_layers", JSONArray().put("audio").put("transcript"))
        val video = JSONObject()
            .put("type", "video")
            .put("uri", "https://www.youtube.com/watch?v=$videoId")
            .put("processing", clip)
        val task = buildString {
            append("Write the Turkish voice-over for the section of the video from ${clock(from)} to ${clock(to)}.")
            about().takeIf { it.isNotBlank() }?.let { append("\nThe video: ").append(it) }
            if (before.isNotEmpty()) {
                append("\nThe lines just before this section, already read aloud (do not repeat them):")
                before.forEach { append("\n").append(it.speaker).append('|').append(it.text) }
            }
        }
        return JSONObject()
            .put("model", model)
            .put("system_instruction", INSTRUCTION)
            .put("input", JSONArray().put(video).put(JSONObject().put("type", "text").put("text", task)))
            .put("generation_config", JSONObject().put("thinking_level", "low"))
    }

    private companion object {
        /** 75.5 → 01:15.5. Google videodaki anları bu biçimde tanıyor. */
        fun clock(t: Double): String {
            val tenths = Math.round(t * 10)
            return String.format(Locale.ROOT, "%02d:%02d.%d", tenths / 600, tenths / 10 % 60, tenths % 10)
        }

        /** "01:15.5", "1:01:15.5" ya da "75.5" → saniye. "[01:15,5]" gibi yazılmışı da anlaşılır. */
        fun seconds(text: String?): Double? =
            text?.trim { !it.isLetterOrDigit() }?.replace(',', '.')?.split(':')?.fold(0.0 as Double?) { sum, part ->
                part.toDoubleOrNull()?.let { value -> sum?.let { it * 60 + value } }
            }

        val INSTRUCTION = """
            You write the Turkish voice-over for YouTube videos. A Turkish narrator reads your lines aloud in step with the video to someone in Türkiye who does not understand the original language. They only hear your lines, so the lines must make complete sense on their own.

            How to translate:
            - Listen to the whole section first and understand what is meant. Then say it the way a Turkish presenter would say it.
            - Never translate word by word and never keep the foreign word order. Write complete, grammatical, natural spoken Turkish sentences that follow from one another.
            - For idioms, jokes and examples use what a Turkish speaker would really say.
            - Keep the names of people, places, brands and products. For technical terms use the word people in that field really use in Turkish.
            - Write numbers, units, symbols and abbreviations in words, the way they are spoken in Turkish.

            How to divide it into lines:
            - One line is one sentence, or two short ones, by one speaker: usually 2 to 8 seconds, never more than 12.
            - start and end are the moments when the original words are spoken, as MM:SS.s from the beginning of the video.
            - The line has to be read aloud between start and end. Aim for at most 15 Turkish characters per second. If it would be longer, drop fillers and repetitions and say it more briefly, but keep every fact.
            - Cover everything that is said, in order. Invent nothing. No sound descriptions, no comments, no speaker names.

            Output only lines in this form, nothing else:
            start|end|speaker|Turkish text
            For example:
            00:12.4|00:16.9|m1|Peki bunu evde nasıl yaparsınız? Önce suyu iyice kaynatın.

            speaker is m for a male voice or f for a female voice, followed by a number for each different person: m1, f1, m2. Keep the same number for the same person.
            If the last sentence is cut off by the end of the section, leave it out and write STOP|start of that sentence as the last line.
            If nobody speaks in the section, write only NONE. If the speech is already in Turkish, write only TURKISH.
        """.trimIndent()
    }
}
