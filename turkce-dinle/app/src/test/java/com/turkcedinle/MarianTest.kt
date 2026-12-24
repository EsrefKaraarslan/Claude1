package com.turkcedinle

import com.turkcedinle.marian.LanguagePack
import com.turkcedinle.marian.LanguagePacks
import com.turkcedinle.marian.Marian
import com.turkcedinle.marian.SentencePiece
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.zip.GZIPInputStream

/**
 * Gerçek dil paketleriyle dener. PAKETLER: paketlerin kurulacağı klasör; olmayanlar iner.
 * DILLER: denenecek diller, örneğin "en ar". CEVRILECEK: dil başına metin dosyalarının klasörü.
 */
class MarianTest {
    private val root = System.getenv("PAKETLER")?.let(::File)

    private fun pack(language: String) =
        if (language == "en") LanguagePack.ENGLISH_TO_TURKISH else LanguagePack.toEnglish(language)!!

    private fun open(language: String): Marian {
        val packs = LanguagePacks(root!!)
        if (!packs.has(pack(language))) {
            packs.downloader(pack(language)) {}.run()
            packs.install(pack(language))
        }
        return packs.open(pack(language))
    }

    @Test
    fun `cümleler anlamlı çevrilir`() {
        assumeTrue(root != null)
        open("en").use { toTurkish ->
            assertEquals("Merhaba, nasılsın?", toTurkish.translate("Hello, how are you?"))
            val turkish = toTurkish.translate("The satellite in space gets the call and then reflects it back down.")
            assertTrue(turkish, "uydu" in turkish)
            assertEquals("", toTurkish.translate("  "))
        }
    }

    @Test
    fun `dosyadaki satırlar çevrilir`() {
        val files = System.getenv("CEVRILECEK")?.let(::File)
        assumeTrue(root != null && files != null)
        for (language in System.getenv("DILLER").orEmpty().split(" ")) {
            open(language).use { model ->
                val lines = File(files, "$language.txt").readLines()
                model.translate(lines.first())
                val start = System.nanoTime()
                val out = lines.map(model::translate)
                println("@ $language: ${lines.size} satır, satır başına ${(System.nanoTime() - start) / 1_000_000 / lines.size} ms")
                File(files, "$language.cikti").writeText(out.joinToString("\n"))
                val folder = LanguagePacks(root!!).folder(pack(language))
                val vocabulary = SentencePiece(File(folder, Marian.VOCABULARY).readBytes())
                File(files, "$language.parca").writeText(lines.joinToString("\n") { vocabulary.encode(it).joinToString(" ") })
            }
        }
    }
}
