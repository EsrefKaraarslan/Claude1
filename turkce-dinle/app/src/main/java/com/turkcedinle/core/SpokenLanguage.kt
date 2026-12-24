package com.turkcedinle.core

/**
 * Konuşulan dili izler. Kısa sözlerin ("Evet", "OK") dili kolay karıştığı için dil ancak
 * yeterince uzun bir metinle ya da üst üste iki kez aynı dil bulununca değişir.
 */
class SpokenLanguage(private val supported: (String) -> Boolean) {
    private var current: String? = null
    private var suspected: String? = null

    /** [found]: [text] için tahmin edilen dilin kodu. Henüz bilinmiyorsa null döner. */
    fun of(text: String, found: String?): String? {
        val language = (SAME[found] ?: found)?.takeIf(supported) ?: return current
        val letters = text.count(Char::isLetter)
        val sure = when {
            language == current -> true
            current == null -> letters >= SHORT || language == suspected
            letters >= LONG -> true
            else -> letters >= SHORT && language == suspected
        }
        suspected = language
        if (sure) current = language
        return current ?: language
    }

    private companion object {
        const val SHORT = 12
        const val LONG = 40

        /** Tahmin edenin ve paketlerin farklı adlandırdığı diller. */
        val SAME = mapOf("no" to "nb", "iw" to "he", "bs" to "hr")
    }
}
