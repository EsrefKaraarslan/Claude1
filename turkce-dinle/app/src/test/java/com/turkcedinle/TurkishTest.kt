package com.turkcedinle

import com.turkcedinle.core.Turkish
import com.turkcedinle.core.Turkish.Ending.OPEN
import com.turkcedinle.core.Turkish.Ending.POSTPOSITION
import com.turkcedinle.core.Turkish.Ending.PREDICATE
import com.turkcedinle.core.Turkish.Ending.SUBORDINATE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class TurkishTest {

    @Test
    fun `yüklemle biten parça tamamdır`() {
        for (text in listOf(
            "Dogma böyle işliyor", "herkes kendi adına karar verebilir", "bunu yapmanın yolu özgürlüktür",
            "ve kimse bizim yerimize karar vermek zorunda değil", "Kanada'ya gitti.", "bunu dün konuştuk",
            "burada büyük ormanlar yoktu,", "yarın yağmur yağacak", "bunu bilmiyorduk", "size birkaç örnek vereceğim",
            "hiç bitmez", "daha çok çalışmalıyız", "Bunu gördünüz mü?", "bilim insanları bunu kullanır", "çok seviyorum",
            "Bunu herkese söyleyin", "araştırmalar bunu doğrular", "iki yumurta ekleyip iyice karıştırın", "şuna bir bakın",
        )) assertEquals(text, PREDICATE, Turkish.endingOf(text))
    }

    @Test
    fun `asıl cümleyi bekleyen yan cümle tanınır`() {
        for (text in listOf(
            "insanların özgürlüğü varsa,", "vatandaşlarımızın refahıyla ilgileniyorsak", "Londra'da yaşarken",
            "Savaş bittiğinde", "arkadan bastırarak", "Bunu duyunca", "hava güzel ise",
        )) assertEquals(text, SUBORDINATE, Turkish.endingOf(text))
        for (text in listOf("ekmeğe ihtiyacım olduğu için", "savaştan sonra,")) assertEquals(text, POSTPOSITION, Turkish.endingOf(text))
    }

    @Test
    fun `yüklemi gelmemiş parça yarımdır`() {
        for (text in listOf(
            "bunu yapmanın yolu", "Avrupa'ya Amerika'dan gelen", "sebze ve et, özellikle", "Antik Roma yemekleri",
            "devletin insanlara verdiği hizmeti", "çok eski bir kadın", "günlük hayatı", "yüz yetmiş beş salata sosu", "orta yaşlı bir kadın", "",
        )) assertEquals(text, OPEN, Turkish.endingOf(text))
    }

    /** CUMLELER: her satırı bir Türkçe cümle olan dosya. Tam cümleler ile sonu kesilmiş hâlleri karşılaştırılır. */
    @Test
    fun `gerçek cümlelerde doğruluk`() {
        val file = System.getenv("CUMLELER").orEmpty()
        assumeTrue(file.isNotEmpty())
        val sentences = File(file).readLines().filter { it.split(' ').size > 5 }
        val missed = sentences.filter { Turkish.endingOf(it) == OPEN }
        val cut = sentences.map { it.split(' ').dropLast(2).joinToString(" ") }
        val wrong = cut.filter { Turkish.endingOf(it) == PREDICATE }
        println("TAM ${sentences.size} cümle, tanınmayan ${missed.size}; KESİK tamam sanılan ${wrong.size}")
        missed.forEach { println("  - ${it.takeLast(60)}") }
        wrong.forEach { println("  + ${it.takeLast(60)}") }
        assertTrue(missed.size < sentences.size / 5)
        assertTrue(wrong.size < sentences.size / 10)
    }
}
