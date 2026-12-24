package com.turkcedinle

import com.turkcedinle.core.Protocol
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class ProtocolTest {

    @Test
    fun `kurulum mesajı belgedeki biçimde`() {
        val setup = JSONObject(Protocol.setup(null)).getJSONObject("setup")
        assertEquals("models/gemini-4-live-translate", setup.getString("model"))
        val generation = setup.getJSONObject("generationConfig")
        assertEquals("AUDIO", generation.getJSONArray("responseModalities").getString(0))
        val translation = generation.getJSONObject("translationConfig")
        assertEquals("tr", translation.getString("targetLanguageCode"))
        assertFalse("Türkçe videolar tekrar edilmesin", translation.getBoolean("echoTargetLanguage"))
        assertFalse("ses seçilmediyse konuşanın sesi kullanılır", generation.has("speechConfig"))
    }

    @Test
    fun `seçilen ses gönderilir`() {
        val voice = JSONObject(Protocol.setup("Kore"))
            .getJSONObject("setup").getJSONObject("generationConfig").getJSONObject("speechConfig")
            .getJSONObject("voiceConfig").getJSONObject("prebuiltVoiceConfig").getString("voiceName")
        assertEquals("Kore", voice)
    }

    @Test
    fun `ses mesajı geçerli json ve aynı baytlar`() {
        val pcm = ByteArray(Protocol.CHUNK_BYTES) { (it * 31).toByte() }
        val audio = JSONObject(Protocol.audio(pcm)).getJSONObject("realtimeInput").getJSONObject("audio")
        assertEquals("audio/pcm;rate=16000", audio.getString("mimeType"))
        assertArrayEquals(pcm, Base64.getDecoder().decode(audio.getString("data")))
        assertTrue(JSONObject(Protocol.STREAM_END).getJSONObject("realtimeInput").getBoolean("audioStreamEnd"))
    }

    @Test
    fun `gelen ses ayıklanır, boş başlangıç parçası atlanır`() {
        val pcm = ByteArray(480) { it.toByte() }
        fun part(b: ByteArray) =
            """{"inlineData":{"mimeType":"audio/pcm;rate=24000","data":"${Base64.getEncoder().encodeToString(b)}"}}"""
        val message = Protocol.parse(
            """{"serverContent":{"modelTurn":{"parts":[${part(ByteArray(4))},${part(pcm)},{"text":"x"}]}}}""",
        )
        assertEquals(1, message.audio.size)
        assertArrayEquals(pcm, message.audio[0])
        assertFalse(message.ready)
    }

    @Test
    fun `durum mesajları`() {
        assertTrue(Protocol.parse("""{"setupComplete":{}}""").ready)
        assertTrue(Protocol.parse("""{"goAway":{"timeLeft":"50s"}}""").goAway)
        val other = Protocol.parse("""{"usageMetadata":{"totalTokenCount":5}}""")
        assertTrue(other.audio.isEmpty() && !other.ready && !other.goAway)
    }

    @Test
    fun `okutma mesajları belgedeki biçimde`() {
        val setup = JSONObject(Protocol.readerSetup("gemini-4-live", "Charon")).getJSONObject("setup")
        assertEquals("models/gemini-4-live", setup.getString("model"))
        assertTrue(setup.has("outputAudioTranscription"))
        val speech = setup.getJSONObject("generationConfig").getJSONObject("speechConfig")
        assertEquals("dil verilmezse ses İngilizceye göre ayarlanıyor", "tr", speech.getString("languageCode"))
        val voice = speech.getJSONObject("voiceConfig").getJSONObject("prebuiltVoiceConfig").getString("voiceName")
        assertEquals("Charon", voice)
        val content = JSONObject(Protocol.line("Nasılsınız?")).getJSONObject("clientContent")
        assertTrue(content.getBoolean("turnComplete"))
        val turn = content.getJSONArray("turns").getJSONObject(0)
        assertEquals("user", turn.getString("role"))
        assertEquals("Nasılsınız?", turn.getJSONArray("parts").getJSONObject(0).getString("text"))
    }
}
