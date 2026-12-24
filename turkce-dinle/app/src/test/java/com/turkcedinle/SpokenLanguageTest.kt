package com.turkcedinle

import com.turkcedinle.core.SpokenLanguage
import org.junit.Assert.assertEquals
import org.junit.Test

class SpokenLanguageTest {
    private val spoken = SpokenLanguage { it in setOf("en", "ar", "nb", "tr", "es") }
    private val long = "This sentence is long enough to be sure about the language."

    @Test
    fun `kısa söz dili değiştirmez`() {
        assertEquals("en", spoken.of(long, "en"))
        assertEquals("en", spoken.of("No, señor.", "es"))
        assertEquals("en", spoken.of(long, "en"))
    }

    @Test
    fun `uzun cümle hemen değiştirir`() {
        spoken.of(long, "en")
        assertEquals("ar", spoken.of("ستنجح عملية البحث عن المفقودين في هذه المنطقة الجبلية", "ar"))
    }

    @Test
    fun `üst üste iki kez duyulan dil kabul edilir`() {
        spoken.of(long, "en")
        assertEquals("en", spoken.of("Muchas gracias amigo", "es"))
        assertEquals("es", spoken.of("Hasta la vista amigo", "es"))
    }

    @Test
    fun `tanınmayan ya da desteklenmeyen dil yok sayılır`() {
        assertEquals(null, spoken.of("asdf", "und"))
        spoken.of(long, "en")
        assertEquals("en", spoken.of(long, "sw"))
        assertEquals("en", spoken.of(long, null))
    }

    @Test
    fun `aynı dilin farklı adları birleşir`() {
        assertEquals("nb", spoken.of("Dette er en ganske lang setning på norsk bokmål.", "no"))
    }
}
