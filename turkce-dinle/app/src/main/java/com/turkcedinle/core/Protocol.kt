package com.turkcedinle.core

import org.json.JSONArray
import org.json.JSONObject
import java.util.Base64

/** Gemini Live Translate ile konuşulan mesajlar. */
object Protocol {
    const val MODEL = "gemini-4-live-translate"
    const val INPUT_RATE = 16_000
    const val OUTPUT_RATE = 24_000

    /** 100 ms'lik 16 kHz, 16 bit, tek kanal ses. */
    const val CHUNK_BYTES = INPUT_RATE / 10 * 2

    private const val PATH =
        "/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent"

    private const val INSTRUCTION =
        "You are interpreting the soundtrack of an online video for a listener in Türkiye. " +
            "Use natural, fluent, everyday Turkish. " +
            "Keep the names of people, brands and products untranslated."

    fun socketUrl(base: String): String = base + PATH

    /** [voice] null ise model, konuşan kişinin sesine benzeyen bir ses kullanır. */
    fun setup(voice: String?): String {
        val generation = JSONObject()
            .put("responseModalities", JSONArray().put("AUDIO"))
            .put(
                "translationConfig",
                JSONObject().put("targetLanguageCode", "tr").put("echoTargetLanguage", false),
            )
        if (voice != null) {
            val prebuilt = JSONObject().put("voiceName", voice)
            generation.put(
                "speechConfig",
                JSONObject().put("voiceConfig", JSONObject().put("prebuiltVoiceConfig", prebuilt)),
            )
        }
        val setup = JSONObject()
            .put("model", "models/$MODEL")
            .put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", INSTRUCTION))),
            )
            .put("generationConfig", generation)
        return JSONObject().put("setup", setup).toString()
    }

    fun audio(pcm: ByteArray): String {
        // Base64 harfleri JSON'da kaçış gerektirmez; saniyede 10 kez çağrıldığı için elle yazılıyor.
        val data = Base64.getEncoder().encodeToString(pcm)
        return """{"realtimeInput":{"audio":{"data":"$data","mimeType":"audio/pcm;rate=$INPUT_RATE"}}}"""
    }

    const val STREAM_END = """{"realtimeInput":{"audioStreamEnd":true}}"""

    /** Sunucudan gelen tek mesajın bizi ilgilendiren kısmı. */
    class Incoming(
        val ready: Boolean,
        val goAway: Boolean,
        val audio: List<ByteArray>,
    )

    fun parse(raw: String): Incoming {
        val json = JSONObject(raw)
        val parts = json.optJSONObject("serverContent")?.optJSONObject("modelTurn")?.optJSONArray("parts")
        val audio = ArrayList<ByteArray>()
        if (parts != null) {
            for (i in 0 until parts.length()) {
                val data = parts.optJSONObject(i)?.optJSONObject("inlineData")?.optString("data").orEmpty()
                if (data.isEmpty()) continue
                val pcm = Base64.getDecoder().decode(data)
                // Sunucu bazen konuşmadan önce birkaç baytlık boş parça gönderiyor.
                if (pcm.size > 4) audio += pcm
            }
        }
        return Incoming(
            ready = json.has("setupComplete"),
            goAway = json.has("goAway"),
            audio = audio,
        )
    }
}
