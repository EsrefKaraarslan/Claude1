package com.turkcedinle

import com.turkcedinle.core.English
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnglishTest {

    @Test
    fun `devamı kesin gelecek söz tanınır`() {
        for (text in listOf("the reason for this is both that freedom is", "This I think is", "a number of your own", "I'm", "we need the", "a former policeman took", "")) {
            assertTrue(text, English.isCutOff(text))
        }
        for (text in listOf("Dogma runs like this", "it was a good idea.", "we can act on our own", "They were right!", "this is how it was made")) {
            assertFalse(text, English.isCutOff(text))
        }
    }

    @Test
    fun `is ile kurulan cümle tanınır`() {
        for (text in listOf("This is my supermarket", "It's a big one", "and that is important", "so this is what the supermarket is like,")) {
            assertTrue(text, English.statesWhatIs(text))
        }
        for (text in listOf("the first thing that is important", "if it is cold", "what is important", "one hundred salad dressings", "this is")) {
            assertFalse(text, English.statesWhatIs(text))
        }
    }
}
