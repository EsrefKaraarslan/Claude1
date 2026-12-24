package com.turkcedinle

import com.turkcedinle.core.Phrase
import com.turkcedinle.core.PhraseCutter
import com.turkcedinle.core.Stop
import com.turkcedinle.core.Token
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PhraseCutterTest {

    /** Kelimeleri [stepMs] arayla söylenmiş gibi verir. */
    private fun speech(text: String, stepMs: Long = 300, fromMs: Long = 0): List<Token> =
        text.split(" ").mapIndexed { i, word -> Token(" $word", fromMs + i * stepMs) }

    private fun cut(tokens: List<Token>, heardMs: Long = tokens.last().atMs): List<String> =
        PhraseCutter().add(tokens, heardMs).map { it.text }

    @Test
    fun `nokta görünce beklemez`() {
        assertEquals(listOf("It is cold.", "Really?"), cut(speech("It is cold. Really? I did")))
    }

    @Test
    fun `virgülde böler ama kısa sözleri bölmez`() {
        assertEquals(
            listOf("When I was a little child,"),
            cut(speech("When I was a little child, I lived in London")),
        )
        assertEquals(emptyList<String>(), cut(speech("Well, yes, I think")))
    }

    @Test
    fun `kısaltma ve sayılarda cümle bitmez`() {
        assertEquals(listOf("Dr. Smith is here."), cut(speech("Dr. Smith is here. He")))
        assertEquals(emptyList<String>(), cut(speech("J. K. Rowling")))
    }

    @Test
    fun `konuşan susunca elindekini verir`() {
        val cutter = PhraseCutter()
        val words = speech("I went home")
        assertEquals(0, cutter.add(words, words.last().atMs + 300).size)
        assertEquals("kısa sözde biraz daha beklenir", 0, cutter.add(emptyList(), words.last().atMs + 1_000).size)
        val ready = cutter.add(emptyList(), words.last().atMs + 1_800)
        assertEquals(listOf("I went home" to Stop.MIDDLE), ready.map { it.text to it.stop })
        assertTrue(cutter.isEmpty)
        // Sessizlik uzayınca konuşmanın durduğu, boş bir parçayla bir kez bildirilir.
        assertEquals(listOf(""), cutter.add(emptyList(), words.last().atMs + 2_300).map { it.text })
        assertEquals(emptyList<Phrase>(), cutter.add(emptyList(), words.last().atMs + 2_800))
        // Cümlenin noktası sonradan gelirse yeni parçaya yapışmaz.
        assertEquals(listOf("Then I slept."), cutter.add(listOf(Token(".", 700)) + speech("Then I slept. And", 300, 4_000), 5_200).map { it.text })
    }

    @Test
    fun `duraklamada bölünen parçanın noktası ya da virgülü sonradan bildirilir`() {
        val words = speech("we went to the old market yesterday")
        val end = words.last().atMs
        for ((mark, stop) in listOf("." to Stop.SENTENCE, "," to Stop.COMMA)) {
            val cutter = PhraseCutter()
            assertEquals(Stop.MIDDLE, cutter.add(words, end + 900).single().stop)
            assertEquals(listOf("" to stop), cutter.add(listOf(Token(mark, end + 700)), end + 1_400).map { it.text to it.stop })
            assertTrue(cutter.isEmpty)
        }
    }

    @Test
    fun `sessizlik uzayınca virgül yerine geçer`() {
        val cutter = PhraseCutter()
        val words = speech("we went to the old market yesterday")
        val end = words.last().atMs
        val loud = ShortArray(1_600) { i -> if (i / 40 % 2 == 0) 6_000 else -6_000 }
        val quiet = ShortArray(1_600)
        val stops = ArrayList<Pair<Long, Stop>>()
        for (at in 0L..end + 1_500 step 100) {
            cutter.listen(if (at < end + 200) loud else quiet, at)
            cutter.add(words.filter { it.atMs + 100 in at..at + 99 }, at + 100).forEach { stops += at + 100 - end to it.stop }
        }
        // Önce söz bölünür; sessizlik yarım saniyeyi geçince bekleyen parça bir kez daha değerlendirilir.
        assertEquals(listOf(Stop.MIDDLE, Stop.COMMA), stops.map { it.second })
        assertTrue("$stops", stops[0].first in 400..700 && stops[1].first in 750..900)
    }

    @Test
    fun `kelimeden ayrı gelen boşluk duraklamayı gizlemez`() {
        val first = speech("we went to the old market")
        val after = first + Token(" ", first.last().atMs + 80) + Token("yesterday", first.last().atMs + 900) + Token(" evening", first.last().atMs + 1_200)
        val phrases = PhraseCutter().add(after, after.last().atMs)
        assertEquals(listOf("we went to the old market"), phrases.map { it.text })
    }

    @Test
    fun `durağı olmayan uzun sözü en uzun arada böler`() {
        val first = speech("one two three four five six seven eight nine ten eleven twelve", 300)
        val second = speech("red blue green black white brown pink gold gray orange yellow purple", 300, first.last().atMs + 500)
        val phrases = PhraseCutter().add(first + second, second.last().atMs)
        assertEquals("one two three four five six seven eight nine ten eleven twelve", phrases.first().text)
    }

    @Test
    fun `uzayan sözü bağlaçtan önce böler`() {
        val words = "we went to the old market near the big river and then bought some fresh bread"
        assertEquals(listOf("we went to the old market near the big river"), cut(speech(words)))
        // "ve" iki cümleyi değil iki ismi bağlıyorsa bölünmez.
        assertEquals(emptyList<String>(), cut(speech("we bought from the old market some fresh white bread and butter today")))
        assertEquals(
            listOf("we bought from the old market some fresh white bread"),
            cut(speech("we bought from the old market some fresh white bread and we went home")),
        )
        // Fransızcada bağlaç olan "car" İngilizcede bölmemeli.
        assertEquals(emptyList<String>(), cut(speech("we went to the old market near the big river by car today")))
    }

    @Test
    fun `parçanın neden bittiği bilinir`() {
        val phrases = PhraseCutter().add(speech("When I was a little child, I lived in London. It"), 4_000)
        assertEquals(listOf(Stop.COMMA, Stop.SENTENCE), phrases.map { it.stop })
        val joined = phrases[0] + phrases[1]
        assertEquals("When I was a little child, I lived in London.", joined.text)
        assertEquals(Stop.SENTENCE, joined.stop)
        assertEquals(phrases[1].endMs - phrases[0].startMs, joined.durationMs)
    }

    @Test
    fun `parçaların zamanı videodakiyle aynıdır`() {
        val phrase = PhraseCutter().add(speech("This is it. Now", 400, fromMs = 10_000), 11_200).single()
        assertEquals(10_000, phrase.startMs)
        assertEquals(11_000, phrase.endMs)
    }

    @Test
    fun `noktalama dışında bir şey yoksa konuşmaz`() {
        val cutter = PhraseCutter()
        assertEquals(emptyList<Phrase>(), cutter.add(listOf(Token(" ...", 0)), 2_000))
        assertTrue(cutter.isEmpty)
    }

    /**
     * Tanıyıcının gerçek konuşmalarda (FLEURS, CC BY 4.0) verdiği kelimeler: hiçbiri
     * kaybolmamalı, parçalar kısa olmalı. KONUSMALAR ile başka kayıtların klasörü,
     * PARCALAR ile parçaların yazdırılması istenebilir.
     */
    @Test
    fun `gerçek konuşmada parçalar kısa kalır ve kelime kaybolmaz`() {
        val folders = listOfNotNull("src/test/resources", System.getenv("KONUSMALAR"))
        for (file in folders.flatMap { File(it).listFiles().orEmpty().filter { f -> f.extension == "json" } }) {
            val name = file.nameWithoutExtension
            val (all, words, waits) = replay(file)
            val phrases = all.filter { it.text.isNotEmpty() }
            val lengths = phrases.map { it.durationMs }.sorted()
            println(
                "$name: ${phrases.size} parça, orta uzunluk ${lengths[lengths.size / 2]} ms, en uzun ${lengths.last()} ms, " +
                    "söz bittikten ortalama ${waits.average().toInt()} ms sonra hazır",
            )
            if (System.getenv("PARCALAR") != null) phrases.forEach { println("   ${it.startMs}-${it.endMs}  ${it.text}") }
            assertEquals(words.letters(), phrases.joinToString("") { it.text }.letters())
            assertTrue("$name en uzun ${lengths.last()}", lengths.last() <= 6_500)
            assertTrue("$name orta ${lengths[lengths.size / 2]}", lengths[lengths.size / 2] in 1_200..4_000)
        }
    }

    private fun String.letters() = filter(Char::isLetterOrDigit)

    private fun replay(file: File): Triple<List<Phrase>, String, List<Long>> {
        val steps = JSONArray(file.readText())
        val cutter = PhraseCutter()
        val phrases = ArrayList<Phrase>()
        val waits = ArrayList<Long>()
        val all = StringBuilder()
        for (i in 0 until steps.length()) {
            val heardMs = steps.getJSONArray(i).getLong(0) / 16
            val raw = steps.getJSONArray(i).getJSONArray(1)
            val tokens = List(raw.length()) { t ->
                Token(raw.getJSONArray(t).getString(0), (raw.getJSONArray(t).getDouble(1) * 1000).toLong())
            }
            tokens.forEach { all.append(it.text) }
            for (phrase in cutter.add(tokens, heardMs)) {
                phrases += phrase
                if (phrase.text.isNotEmpty()) waits += heardMs - phrase.endMs
            }
        }
        phrases += cutter.finish()
        return Triple(phrases, all.toString().trim().replace(Regex("\\s+"), " "), waits)
    }
}
