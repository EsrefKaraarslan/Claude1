package com.turkcedinle.core

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.Base64

/** Türkçe sözleri Google'ın hazır seslerinden biriyle okutur. */
class Speech(
    private val google: Google,
    private val models: Models = Models("gemini-3.8-flash-lite-tts", "gemini-3.8-flash-tts", "gemini-3.1-flash-tts-preview"),
    private val note: (String) -> Unit = {},
    /** Konuşan kişiye (m1, f1…) uygun sesin adı. */
    private val voice: (speaker: String) -> String,
) : Dubbing.Reader {

    override suspend fun read(line: Line): ByteArray? = models.use { model ->
        val pcm = ByteArrayOutputStream()
        google.stream(request(model, line)).collect { delta ->
            if (delta.optString("type") == "audio") pcm.write(Base64.getDecoder().decode(delta.getString("data")))
        }
        note("hazır ses: $model")
        Pcm.trim(pcm.toByteArray(), SAMPLE_RATE).takeIf { it.isNotEmpty() }
    }

    private fun request(model: String, line: Line): JSONObject {
        val text = JSONObject().put("type", "text").put("text", line.text)
        val input = JSONObject().put("type", "user_input").put("content", JSONArray().put(text))
        val speaker = JSONObject().put("voice", voice(line.speaker)) // Dili model kendisi tanıyor.
        return JSONObject()
            .put("model", model)
            .put("input", JSONArray().put(input))
            .put("response_format", JSONObject().put("type", "audio").put("mime_type", "audio/l16"))
            .put("generation_config", JSONObject().put("speech_config", JSONArray().put(speaker)))
    }

    companion object {
        const val SAMPLE_RATE = 24_000
    }
}
