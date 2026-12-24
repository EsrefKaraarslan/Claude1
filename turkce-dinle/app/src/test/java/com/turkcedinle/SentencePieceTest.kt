package com.turkcedinle

import com.turkcedinle.marian.ProtoWriter
import com.turkcedinle.marian.SentencePiece
import org.junit.Assert.assertEquals
import org.junit.Test

class SentencePieceTest {
    private fun vocabulary(vararg pieces: Triple<String, Float, Int>) = SentencePiece(
        ProtoWriter().apply {
            for ((text, score, type) in pieces) message(1) {
                text(1, text)
                float(2, score)
                number(3, type.toLong())
            }
        }.toByteArray(),
    )

    private val bytes = (0..255).map { Triple("<0x%02X>".format(it), 0f, 6) }
    private val small = vocabulary(
        Triple("</s>", 0f, 3), Triple("<unk>", 0f, 2),
        Triple("▁", -4f, 1), Triple("▁gel", -3f, 1), Triple("di", -2f, 1), Triple("▁geldi", -9f, 1),
        Triple("m", -3f, 1), Triple("e", -4f, 1), Triple("l", -4f, 1), Triple("g", -4f, 1),
        *bytes.toTypedArray(),
    )

    @Test
    fun `en olası parçalar seçilir`() {
        // ▁gel + di (-5), tek parça ▁geldi'den (-9) daha olası.
        assertEquals(listOf(3, 4, 6), small.encode("geldim").toList())
        assertEquals("geldim", small.decode(listOf(3, 4, 6)))
    }

    @Test
    fun `fazla boşluklar sayılmaz`() {
        assertEquals(small.encode("gel gel").toList(), small.encode("  gel   gel ").toList())
        assertEquals(0, small.encode("   ").size)
    }

    @Test
    fun `sözlükte olmayan harf baytlarıyla yazılır`() {
        val ids = small.encode("gelş")
        assertEquals(listOf(3, 10 + 0xC5, 10 + 0x9F), ids.toList())
        assertEquals("gelş", small.decode(ids.toList()))
    }
}
