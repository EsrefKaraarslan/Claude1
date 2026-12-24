package com.turkcedinle.core

import org.json.JSONArray
import org.json.JSONObject

/** Videonun Türkçe seslendirme metnini Google'a yazdırır. Google videoyu YouTube linkinden kendisi dinler. */
class Script(
    private val google: Google,
    private val videoId: String,
    private val models: Models = Models("gemini-helium", "gemini-3.8-flash", "gemini-3.5-flash-lite"),
    /** Videonun adı ve kanalı; konuyu baştan bilmek terimlerin doğru çevrilmesine yarar. */
    private val about: () -> String,
) : Dubbing.Writer {

    override suspend fun write(
        from: Double,
        to: Double,
        before: List<Line>,
        emit: suspend (Line) -> Unit,
    ): Double = models.use { model ->
        val text = StringBuilder()
        var reached = to
        suspend fun take(raw: String) {
            val parts = raw.trim().split('|', limit = 4)
            if (parts[0] == "STOP") parts.getOrNull(1)?.toDoubleOrNull()?.let { reached = it }
            val line = parse(parts) ?: return
            if (line.start < to) emit(line)
        }
        google.stream(request(model, from, to, before)).collect { delta ->
            if (delta.optString("type") != "text") return@collect
            text.append(delta.getString("text"))
            while (true) {
                val end = text.indexOf("\n").takeIf { it >= 0 } ?: break
                take(text.substring(0, end))
                text.delete(0, end + 1)
            }
        }
        take(text.toString())
        reached
    }

    private fun parse(parts: List<String>): Line? {
        if (parts.size < 4 || parts[3].isBlank()) return null
        val start = parts[0].toDoubleOrNull() ?: return null
        val end = parts[1].toDoubleOrNull() ?: return null
        return Line(start, end, parts[2].trim(), parts[3].trim())
    }

    private fun request(model: String, from: Double, to: Double, before: List<Line>): JSONObject {
        val clip = JSONObject()
            .put("type", "static")
            .put("start_offset", "${from}s")
            .put("end_offset", "${to}s")
            .put("content_layers", JSONArray().put("audio").put("transcript"))
        val video = JSONObject()
            .put("type", "video")
            .put("uri", "https://www.youtube.com/watch?v=$videoId")
            .put("processing", clip)
        val task = buildString {
            append("Write the Turkish voice-over for the part of the video between $from and $to seconds.")
            about().takeIf { it.isNotBlank() }?.let { append("\nThe video: ").append(it) }
            if (before.isNotEmpty()) {
                append("\nThe lines just before this part, already read aloud (do not repeat them):")
                before.forEach { append("\n").append(it.speaker).append('|').append(it.text) }
            }
        }
        return JSONObject()
            .put("model", model)
            .put("system_instruction", INSTRUCTION)
            .put("input", JSONArray().put(video).put(JSONObject().put("type", "text").put("text", task)))
            .put("generation_config", JSONObject().put("thinking_level", "low"))
    }

    companion object {
        const val INSTRUCTION = "" // Denemelerden sonra yazılacak.
    }
}
