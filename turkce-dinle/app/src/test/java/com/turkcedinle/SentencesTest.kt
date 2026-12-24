package com.turkcedinle

import com.turkcedinle.marian.Sentences
import org.junit.Assert.assertEquals
import org.junit.Test

class SentencesTest {
    private fun check(text: String, vararg expected: String) = assertEquals(expected.toList(), Sentences.split(text))

    @Test
    fun `cümleler ayrılır`() {
        check("It works. Does it? Yes!", "It works.", "Does it?", "Yes!")
        check("هل أنت بخير؟ نعم. شكرا", "هل أنت بخير؟", "نعم.", "شكرا")
        check("我来了。你好吗？", "我来了。", "你好吗？")
        check("no full stop here", "no full stop here")
        check("  ")
    }

    @Test
    fun `kısaltmadaki nokta cümleyi bitirmez`() {
        check("Dr. Mall met J. Smith in the U.S. Senate.", "Dr. Mall met J. Smith in the U.S. Senate.")
        check("It costs 3.5 dollars.", "It costs 3.5 dollars.")
        check("and so on. but not this", "and so on. but not this")
    }
}
