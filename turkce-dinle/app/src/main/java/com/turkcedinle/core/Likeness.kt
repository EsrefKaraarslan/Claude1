package com.turkcedinle.core

import java.util.Locale

/** Okunan ile okunması gerekenin benzerliği. */
object Likeness {
    /**
     * 0 (hiç benzemiyor) ile 1 (aynı) arası. Noktalama ve büyük harf sayılmaz.
     * [heard] sayıları rakamla yazmışsa yalnızca içindeki harflere bakılır: "1995" ile
     * "bin dokuz yüz doksan beş" aynı okunur.
     */
    fun of(text: String, heard: String): Double {
        val wanted = pairs(text)
        val got = pairs(heard)
        if (wanted.isEmpty() || got.isEmpty()) return if (letters(text) == letters(heard)) 1.0 else 0.0
        val left = wanted.groupingBy { it }.eachCount().toMutableMap()
        val common = got.count { pair ->
            val n = left[pair] ?: 0
            if (n > 0) left[pair] = n - 1
            n > 0
        }
        val total = if (heard.any(Char::isDigit)) 2 * got.size else wanted.size + got.size
        return 2.0 * common / total
    }

    private fun pairs(text: String) = letters(text).zipWithNext { a, b -> "$a$b" }

    private fun letters(text: String) = text.lowercase(Locale.forLanguageTag("tr")).filter(Char::isLetter)
}
