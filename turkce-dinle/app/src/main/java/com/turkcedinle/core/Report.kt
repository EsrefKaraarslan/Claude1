package com.turkcedinle.core

import java.util.Locale

/**
 * Linkle izlerken olup bitenlerin kaydı. Bir sorun olursa kullanıcı kopyalayıp gönderebilir.
 * Yalnızca bellekte durur; içinde anahtar yoktur.
 */
class Report {
    private val begin = System.nanoTime()
    private val entries = ArrayList<String>()

    @Synchronized
    fun note(text: String) {
        entries += String.format(Locale.ROOT, "%.1f %s", (System.nanoTime() - begin) / 1e9, text)
        // Uzun videoda başı ve sonu yeter; sorunlar genellikle oralarda.
        if (entries.size > FIRST + LAST) entries.removeAt(FIRST)
    }

    @Synchronized
    fun text(): String = entries.joinToString("\n")

    private companion object {
        const val FIRST = 120
        const val LAST = 180
    }
}
