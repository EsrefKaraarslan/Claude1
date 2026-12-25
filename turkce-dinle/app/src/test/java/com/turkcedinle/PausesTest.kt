package com.turkcedinle

import com.turkcedinle.core.Pauses
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PausesTest {
    /** Saniye cinsinden sırayla ses, sessizlik, ses… Başında ve sonunda da biraz sessizlik olur. */
    private fun sound(vararg seconds: Double): ByteArray =
        doubleArrayOf(0.3, *seconds, 0.3).foldIndexed(ByteArray(0)) { i, all, length ->
            all + ByteArray((length * 24_000).toInt() * 2) { if (i % 2 == 1 && it % 2 == 1) (if (it % 4 == 1) 32 else -32) else 0 }
        }

    /** Bölünen sözlerin süreleri. Her birinin kenarında 0,1 saniyelik pay kalır. */
    private fun split(pcm: ByteArray, vararg lengths: Int) =
        Pauses.split(pcm, 24_000, lengths.toList())?.map { it?.let { Math.round((it.size / 48_000.0 - 0.1) * 10) / 10.0 } }

    @Test
    fun `sözler aralarındaki sessizlikten bölünür`() {
        assertEquals(listOf(2.0, 4.0, 1.0), split(sound(2.0, 0.7, 4.0, 0.5, 1.0), 32, 66, 15))
        assertEquals(listOf(2.0), split(sound(2.0), 32))
    }

    @Test
    fun `cümlenin içindeki durak iki sözün arası sanılmaz`() {
        // Gerçek bir okumadan: "…üretmek zor." 0,24 "…iyimserlik veriyor." 0,58 "Dokunma" 0,36 "hissi zor."
        assertEquals(listOf(2.4, 2.1, 6.9), split(sound(2.4, 0.58, 2.1, 0.24, 5.0, 0.36, 1.5), 37, 41, 113))
        assertEquals(listOf(1.7, 4.3), split(sound(0.2, 0.7, 0.8, 0.45, 4.3), 18, 78))
    }

    @Test
    fun `neredeyse hiç durulmadan geçilen söz de ayrılır`() {
        assertEquals(listOf(2.0, 4.0, 3.0), split(sound(2.0, 0.7, 4.0, 0.06, 3.0), 32, 66, 49))
    }

    @Test
    fun `uzun okuma çabucak bölünür`() {
        // Üç dakikalık, 45 sözlük okuma; her sözün ortasında uzunca bir durak da var.
        val seconds = DoubleArray(45 * 4) { listOf(1.9, 0.5, 1.3, 0.6)[it % 4] }.dropLast(1).toDoubleArray()
        val pcm = sound(*seconds)
        val begin = System.nanoTime()
        assertEquals(List(45) { 3.7 }, split(pcm, *IntArray(45) { 55 }))
        assertEquals(0.0, (System.nanoTime() - begin) / 1e9, 1.0)
    }

    @Test
    fun `sözlerle bağdaşmayan ses bölünmez`() {
        assertNull("sessizlik yok", split(sound(6.0), 40, 40))
        assertNull("çok şey okunmamış", split(sound(1.0, 0.5, 1.0), 45, 45))
        assertEquals("okunmayan söz ayrılır", listOf(3.0, null, 3.0, 3.0), split(sound(3.0, 0.7, 0.4, 0.7, 3.0, 0.7, 3.0), 49, 49, 49, 49))
        assertNull("ses hiç gelmemiş", split(ByteArray(0), 40, 40))
    }
}
