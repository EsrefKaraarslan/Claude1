package com.turkcedinle.core

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.floor

/** Videonun Türkçe seslendirme metnini Google'a yazdırır. Google videoyu YouTube linkinden kendisi dinler. */
class Script(
    private val google: Google,
    private val videoId: String,
    /** En iyi çevirenden başlayarak. İlk satırları bazen yarım dakikadan geç geliyor. */
    private val good: List<String> = listOf("gemini-helium", "gemini-4-hydrogen", "gemini-3.8-flash", "gemini-3.6-flash"),
    /** Birkaç saniyede yazanlar. Çevirileri daha zayıf olduğu için yalnız vakit darken kullanılırlar. */
    private val quick: List<String> = listOf("gemini-3.5-flash-lite", "gemini-3.1-flash-lite"),
    private val limits: Limits = Limits(),
    private val note: (String) -> Unit = {},
    /** Videonun adı ve kanalı; konuyu baştan bilmek terimlerin doğru çevrilmesine yarar. */
    private val about: () -> String,
) : Dubbing.Writer {

    class Limits(
        /** Video bölüme bundan az sürede varacaksa bölümü hızlı modeller yazar. */
        val hurry: Double = 30.0,
        /** Bölüme bu kadar saniye kala iyi modelin ilk satırı gelmediyse iş hızlı olana verilir. */
        val reserve: Double = 18.0,
        /** Hızlı modeller uzun bölümde zamanları karıştırabiliyor. */
        val quickSection: Double = 120.0,
        val quickPatience: Double = 12.0,
        val patience: Double = 110.0,
    )

    private val best = Models(*good.toTypedArray())
    private val fast = Models(*quick.toTypedArray())

    /**
     * Modele görüntü değil, yalnızca ses ve videonun zamanlı yazısı verilir; böylesi daha hızlı.
     * Bunu kabul etmeyen bir model çıkarsa video olduğu gibi verilir.
     */
    private var soundOnly = true

    override suspend fun write(part: Dubbing.Part, emit: suspend (Line) -> Unit): Double {
        val asked = System.nanoTime()
        val hurry = part.ahead < limits.hurry
        var begun = false
        var failure: GoogleException? = null
        // Google'ın yoğunluğu çoğu kez bir an sürüyor; hızlı modeller bu yüzden bir daha denenir.
        for (models in if (hurry) listOf(fast, fast, best) else listOf(best, fast, fast)) {
            if (models === fast && failure?.trouble?.problem?.fatal == false) delay(AGAIN_MS)
            try {
                return models.use(begun = { begun }) { model ->
                    val patience = when {
                        models === fast -> limits.quickPatience
                        hurry -> limits.patience
                        else -> minOf(part.ahead - limits.reserve - since(asked), limits.patience)
                    }
                    if (patience <= 0) throw GoogleException(Trouble(Problem.SERVER, "beklemeye vakit yok"))
                    val to = if (models === fast) minOf(part.to, part.from + limits.quickSection) else part.to
                    val lines = Lines(part.from, to, part.last && to == part.to) {
                        begun = true
                        emit(it)
                    }
                    ask(model, part, lines, patience)
                    lines.reached
                }
            } catch (e: GoogleException) {
                if (begun || e.trouble.problem !in Models.ELSEWHERE) throw e
                // Geçici bir sorun da varsa o bildirilir, yeniden denensin.
                if (failure == null || failure.trouble.problem.fatal && !e.trouble.problem.fatal) failure = e
            }
        }
        throw failure!!
    }

    private suspend fun ask(model: String, part: Dubbing.Part, lines: Lines, patience: Double) {
        val begin = System.nanoTime()
        try {
            try {
                ask(model, part, lines, patience, soundOnly)
            } catch (e: GoogleException) {
                if (e.trouble.problem != Problem.REJECTED || !soundOnly) throw e
                note("yalnız sesle olmadı: ${e.trouble.reply}")
                ask(model, part, lines, patience, soundOnly = false)
                soundOnly = false
            }
        } catch (e: GoogleException) {
            note(String.format(Locale.ROOT, "yazı gelmedi: %.1f sn, %s %s", since(begin), e.trouble.problem, e.trouble.reply))
            throw e
        }
        note(String.format(Locale.ROOT, "yazı bitti: %.1f sn, ulaştığı yer %s", since(begin), clock(lines.reached)))
    }

    private suspend fun ask(model: String, part: Dubbing.Part, lines: Lines, patience: Double, soundOnly: Boolean) {
        note("yazı istendi: ${clock(part.from)}–${clock(lines.to)} $model")
        val begin = System.nanoTime()
        val text = StringBuilder()
        var silent = true
        google.stream(request(model, part, lines.to, soundOnly))
            .filter { it.optString("type") == "text" }
            .within((patience * 1000).toLong(), STALL_MS)
            .collect { delta ->
                if (silent) note(String.format(Locale.ROOT, "ilk yazı %.1f sn sonra geldi", since(begin)))
                silent = false
                text.append(delta.getString("text"))
                while (true) {
                    val end = text.indexOf("\n").takeIf { it >= 0 } ?: break
                    lines.take(text.substring(0, end))
                    text.delete(0, end + 1)
                }
            }
        lines.take(text.toString())
        lines.finish()
    }

    private fun since(nanos: Long) = (System.nanoTime() - nanos) / 1e9

    /** Gelen satırları sözlere çevirir. */
    private inner class Lines(
        val from: Double,
        val to: Double,
        val last: Boolean,
        val emit: suspend (Line) -> Unit,
    ) {
        var reached = to
            private set
        private var shift: Double? = null

        /** Son söz. Yarım kalmış olabilir, o yüzden ancak ardından bir satır daha gelince verilir. */
        private var held: Line? = null

        suspend fun take(raw: String) {
            if (raw.isBlank()) return
            note(raw.trim())
            val parts = raw.trim().split('|', limit = 4)
            val stop = parts[0] == "STOP"
            val first = seconds(parts.getOrNull(if (stop) 1 else 0)) ?: return
            // Model zamanı videonun değil, kendisine verilen bölümün başından sayıyor olabilir.
            val late = shift ?: (if (first < from - 5) from else 0.0).also { shift = it }
            val start = first + late
            val text = parts.getOrNull(3)?.trim().orEmpty()
            if (stop || text.startsWith("STOP")) { // Bazen söz gibi yazıyor: "03:44|03:56|m1|STOP|03:56"
                reached = minOf(reached, start)
                return
            }
            val end = late + (seconds(parts.getOrNull(1)) ?: return)
            if (text.isEmpty() || start >= to) return
            // Başlangıcın dakikası bazen geride kalıyor: "01:06.8|02:11.7". Hiçbir söz bir dakika sürmez.
            val line = Line(start + 60 * floor(maxOf(end - start, 0.0) / 60), end, parts[2].trim(), text)
            val before = held
            held = if (before != null && unfinished(before, line)) {
                before.copy(end = line.end, text = "${before.text} ${line.text}")
            } else {
                before?.let { emit(it) }
                line
            }
        }

        /** Bir cümle iki satıra bölünmüş; tek solukta okunsun. */
        private fun unfinished(line: Line, next: Line) = line.text.last().let { it.isLetterOrDigit() || it == ',' } &&
            line.speaker == next.speaker && next.start - line.end < 1 && next.end - line.start < 15

        suspend fun finish() {
            val line = held ?: return
            // Bölümün sonunda kesilen cümle yine de yazılmışsa sonraki bölümde baştan yazılır.
            if (!last && line.end > to - 1) reached = minOf(reached, line.start)
            if (line.start < reached) emit(line)
        }
    }

    private fun request(model: String, part: Dubbing.Part, to: Double, soundOnly: Boolean): JSONObject {
        val clip = JSONObject()
            .put("type", "static")
            .put("start_offset", "${part.from}s")
            .put("end_offset", "${to}s")
        if (soundOnly) clip.put("content_layers", JSONArray().put("audio").put("transcript"))
        val video = JSONObject()
            .put("type", "video")
            .put("uri", "https://www.youtube.com/watch?v=$videoId")
            .put("processing", clip)
        val task = buildString {
            append("Write the Turkish voice-over for the section of the video from ${clock(part.from)} to ${clock(to)}.")
            about().takeIf { it.isNotBlank() }?.let { append("\nThe video: ").append(it) }
            if (part.before.isNotEmpty()) {
                append("\nThe lines just before this section, already read aloud (do not repeat them):")
                part.before.forEach { append("\n").append(it.speaker).append('|').append(it.text) }
            }
        }
        return JSONObject()
            .put("model", model)
            .put("system_instruction", INSTRUCTION)
            .put("input", JSONArray().put(video).put(JSONObject().put("type", "text").put("text", task)))
            .put("generation_config", JSONObject().put("thinking_level", "low"))
    }

    private companion object {
        /** Yazmaya başlamış model bu kadar susarsa yanıt yarıda kalmıştır. */
        const val STALL_MS = 25_000L
        const val AGAIN_MS = 1_000L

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
