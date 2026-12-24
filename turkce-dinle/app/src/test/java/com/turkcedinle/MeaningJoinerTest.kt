package com.turkcedinle

import com.turkcedinle.core.MeaningJoiner
import com.turkcedinle.core.Phrase
import com.turkcedinle.core.Stop
import com.turkcedinle.core.Translation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MeaningJoinerTest {
    private val asked = ArrayList<String>()

    /** İngilizce ve Türkçeleri yan yana verilen sözleri "çevirir". */
    private fun joiner(vararg known: Pair<String, String>) = MeaningJoiner { text ->
        asked += text
        Translation(text, known.toMap().getValue(text))
    }

    private fun phrase(text: String, fromMs: Long, toMs: Long, stop: Stop) = Phrase(text, fromMs, toMs, stop)

    @Test
    fun `yüklemi olan parça hemen söylenir, olmayan devamını bekler`() {
        val joiner = joiner(
            "you can go home" to "eve gidebilirsin",
            "the best way" to "en iyi yol",
            "the best way is to walk" to "en iyi yol yürümektir",
        )
        assertEquals("eve gidebilirsin", joiner.add(phrase("you can go home", 0, 1_800, Stop.MIDDLE))?.turkish)
        assertNull(joiner.add(phrase("the best way", 2_000, 3_000, Stop.MIDDLE)))
        val said = joiner.add(phrase("is to walk", 3_400, 4_400, Stop.MIDDLE))!!
        assertEquals("en iyi yol yürümektir", said.turkish)
        assertEquals(2_000L, said.phrase.startMs)
        assertEquals(4_400L, said.phrase.endMs)
    }

    @Test
    fun `İngilizcesi ortada kesilen parça, Türkçesi tamam görünse de bekler`() {
        val joiner = joiner(
            "the reason for this is that freedom is" to "bunun nedeni özgürlüktür",
            "the reason for this is that freedom is good" to "bunun nedeni özgürlüğün iyi olmasıdır",
        )
        assertNull(joiner.add(phrase("the reason for this is that freedom is", 0, 2_800, Stop.MIDDLE)))
        assertEquals("bunun nedeni özgürlüğün iyi olmasıdır", joiner.add(phrase("good", 3_300, 3_700, Stop.MIDDLE))?.turkish)
    }

    @Test
    fun `virgülle ayrılan uzun söz bekletilmez, kısası bekletilir`() {
        val joiner = joiner(
            "bread, eggs, milk and butter," to "ekmek, yumurta, süt ve tereyağı,",
            "in fact," to "aslında,",
            "in fact, it is late." to "aslında geç oldu.",
        )
        assertEquals("ekmek, yumurta, süt ve tereyağı,", joiner.add(phrase("bread, eggs, milk and butter,", 0, 2_500, Stop.COMMA))?.turkish)
        assertNull(joiner.add(phrase("in fact,", 2_600, 3_300, Stop.COMMA)))
        assertEquals("aslında geç oldu.", joiner.add(phrase("it is late.", 3_400, 4_400, Stop.SENTENCE))?.turkish)
    }

    @Test
    fun `sonradan gelen nokta, bekleyen parçayı yeniden çevirmeden söyletir`() {
        val joiner = joiner("a very old house" to "çok eski bir ev")
        assertNull(joiner.add(phrase("a very old house", 0, 1_500, Stop.MIDDLE)))
        assertEquals("çok eski bir ev", joiner.add(phrase("", 2_000, 2_000, Stop.SENTENCE))?.turkish)
        assertEquals(1, asked.size)
        assertNull("bir kez söylenir", joiner.add(phrase("", 4_000, 4_000, Stop.SENTENCE)))
    }

    @Test
    fun `devamı gecikirse eldeki söylenir`() {
        val joiner = joiner("making machines for difficult jobs" to "zor işler için makineler yapmak", "because of the" to "yüzünden")
        assertNull(joiner.add(phrase("making machines for difficult jobs", 10_000, 13_500, Stop.MIDDLE)))
        assertNull(joiner.giveUp(16_000))
        assertEquals("zor işler için makineler yapmak", joiner.giveUp(17_100)?.turkish)
        assertNull("bir kez söylenir", joiner.giveUp(17_200))

        assertNull(joiner.add(phrase("because of the", 20_000, 21_000, Stop.MIDDLE)))
        assertNull("ortada kesilen söz tek başına söylenmez", joiner.giveUp(29_000))
    }

    @Test
    fun `arkada parça hazırsa ara çeviriyle vakit kaybedilmez`() {
        val joiner = joiner("we went home and slept." to "eve gidip uyuduk.")
        assertNull(joiner.add(phrase("we went home", 0, 1_200, Stop.MIDDLE), moreReady = true))
        assertEquals("eve gidip uyuduk.", joiner.add(phrase("and slept.", 1_300, 2_200, Stop.SENTENCE), moreReady = true)?.turkish)
        assertEquals(listOf("we went home and slept."), asked)
    }

    @Test
    fun `çevrilecek bir şey yoksa bir şey söylenmez`() {
        val joiner = MeaningJoiner { null }
        assertNull(joiner.add(phrase("Bu zaten Türkçe.", 0, 1_500, Stop.SENTENCE)))
        assertNull(joiner.add(phrase("", 2_000, 2_000, Stop.SENTENCE)))
    }
}
