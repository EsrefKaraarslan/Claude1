package com.turkcedinle.marian

/** Metni cümlelerine ayırır. */
object Sentences {
    /** Nokta, soru ya da ünlem işareti; ardından boşluk ve yeni bir cümle başı. */
    private val END = Regex("(?<=[.!?…؟。！？।])[\"'”’»)]*\\s+(?=[\\p{Lu}\\p{Lo}\\p{Lt}\\d\"“«¿¡'‘-])|(?<=[。！？])(?=.)")

    /** "Dr." ya da "U.S." gibi, cümleyi bitirmeyen noktalar. */
    private val SHORT = Regex("(^|[\\s\"'“(])(\\p{Lu}|Mr|Mrs|Ms|Dr|Prof|St|Jr|Sr|vs|No|Sra|Sr|Hr|Fr|M|Mme|(\\p{L}\\.)+\\p{L})\\.$")

    fun split(text: String): List<String> {
        val found = ArrayList<String>()
        var start = 0
        for (end in END.findAll(text)) {
            val sentence = text.substring(start, end.range.first)
            if (SHORT.containsMatchIn(sentence)) continue
            found += text.substring(start, end.range.last + 1).trim()
            start = end.range.last + 1
        }
        text.substring(start).trim().takeIf { it.isNotEmpty() }?.let(found::add)
        return found
    }
}
