package com.turkcedinle.core

import kotlin.math.max

/** Tanınan bir kelime parçası. Yeni kelimeler boşlukla başlar. [atMs], söylendiği an. */
data class Token(val text: String, val atMs: Long)

/** Parçanın neden orada bittiği. */
enum class Stop {
    /** Nokta, soru işareti ya da uzun sessizlik. */
    SENTENCE,
    COMMA,

    /** Kısa duraklama, bağlaç ya da uzunluk sınırı; cümle büyük olasılıkla sürüyor. */
    MIDDLE,
}

/**
 * Cümlenin bir parçası ve videoda söylendiği aralık. Metni boşsa yeni bir söz değildir:
 * önceki parçanın [stop]'u sonradan belli olmuştur.
 */
data class Phrase(val text: String, val startMs: Long, val endMs: Long, val stop: Stop) {
    val durationMs: Long get() = endMs - startMs

    operator fun plus(next: Phrase) = Phrase("$text ${next.text}", startMs, next.endMs, next.stop)
}

/**
 * Akan konuşmayı bölünebileceği yerlerden böler: nokta, virgül, kısa duraklama ya da
 * "ama, çünkü" gibi bir bağlaç. Çeviri videonun gerisinde kalmasın diye cümlenin bitmesi
 * beklenmez. Parçanın tek başına anlamlı olup olmadığına burada bakılmaz; anlamsızsa
 * [MeaningJoiner] onu bir sonrakiyle birleştirir.
 */
class PhraseCutter {
    private val pending = ArrayList<Token>()
    private val pauses = PauseFinder()
    private var lastWordMs: Long? = null
    private var spaceBefore = false

    /** Son verilen parçanın cümlesi sürüyor olabilir. */
    private var unfinished = false
    private var longPauseTold = false

    val isEmpty: Boolean get() = pending.isEmpty()

    /** Kelimelerin geldiği ses; araları bulmaya yarar. [atMs]: başladığı an. */
    fun listen(samples: ShortArray, atMs: Long) = pauses.add(samples, atMs)

    /** Yeni [tokens]'ı ekler. [heardMs]: tanıyıcı sesin buraya kadarını işledi. */
    fun add(tokens: List<Token>, heardMs: Long): List<Phrase> {
        for (token in tokens) {
            // Tanıyıcı bazen kelimenin boşluğunu, kelime söylenmeden önce ayrı verir.
            if (token.text.isBlank()) {
                spaceBefore = true
                continue
            }
            pending += if (spaceBefore) token.copy(text = " ${token.text.trimStart()}") else token
            spaceBefore = false
            if (token.isWord()) lastWordMs = token.atMs
        }
        val ready = ArrayList<Phrase>()
        lateStop()?.let(ready::add)
        while (true) {
            val (count, stop) = nextCut() ?: break
            take(count, stop)?.let(ready::add)
        }
        // Son kelimeden sonra ses var ama yeni kelime yok: konuşan durakladı.
        val pause = heardMs - RECOGNITION_DELAY_MS - (lastWordMs ?: return ready)
        if (pending.isNotEmpty() && isBreath(pending.last().atMs + WORD_MS - pending.first().atMs, max(pause, quiet(heardMs)))) {
            take(pending.size, Stop.MIDDLE)?.let(ready::add)
        }
        if (pause >= SILENCE_MS) ready += finish()
        else if (unfinished && !longPauseTold && pending.isEmpty() && quiet(heardMs) - WORD_MS >= LONG_PAUSE_MS) {
            longPauseTold = true
            ready += Phrase("", heardMs, heardMs, Stop.COMMA)
        }
        return ready
    }

    /** Süren sessizliğin [gapBefore] ölçüsüyle süresi. Son kelime daha gelmemiş olabilirse 0. */
    private fun quiet(heardMs: Long): Long {
        val since = pauses.quietSinceMs ?: return 0
        val settled = heardMs - since >= LATEST_WORD_MS + RECOGNITION_DELAY_MS && (pending.lastOrNull()?.atMs ?: 0) <= since + LATEST_WORD_MS
        return if (settled) heardMs - since + WORD_MS else 0
    }

    /** Konuşma durdu: elde kalanı ve ardından boş bir parça verir. */
    fun finish(): List<Phrase> {
        val at = lastWordMs ?: return emptyList()
        lastWordMs = null
        val rest = take(pending.size, Stop.SENTENCE)
        unfinished = false
        return listOfNotNull(rest, Phrase("", at, at, Stop.SENTENCE))
    }

    /** Duraklamada bölünen parçanın noktası ya da virgülü sonradan geldiyse onu bildirir. */
    private fun lateStop(): Phrase? {
        val marks = pending.takeWhile { it.text.trim().all { c -> c in SENTENCE_END || c in CLAUSE_END } }
        if (marks.isEmpty()) return null
        pending.subList(0, marks.size).clear()
        if (!unfinished) return null
        val ended = marks.any { it.text.any { c -> c in SENTENCE_END } }
        if (ended) unfinished = false
        return Phrase("", marks[0].atMs, marks[0].atMs, if (ended) Stop.SENTENCE else Stop.COMMA)
    }

    /** Bölünecek yer: ilk parçaya girecek [Token] sayısı ve durak. Henüz bölünmeyecekse null. */
    private fun nextCut(): Pair<Int, Stop>? {
        val start = pending.firstOrNull()?.atMs ?: return null
        for (i in pending.indices) {
            val next = pending.getOrNull(i + 1)
            if (next != null && !next.startsWord()) continue
            val length = pending[i].atMs + WORD_MS - start
            val mark = pending[i].text.trimEnd().lastOrNull() ?: ' '
            if (mark in SENTENCE_END && !isAbbreviation(i)) return i + 1 to Stop.SENTENCE
            if (mark in CLAUSE_END && length >= MIN_CLAUSE_MS) return i + 1 to Stop.COMMA
            if (next == null) continue
            val gap = gapBefore(i + 1)
            if (isBreath(length, gap)) return i + 1 to Stop.MIDDLE
            if ((length >= MIN_JOINED_MS || length >= 900 && gap >= 450) && startsClause(i + 1)) return i + 1 to Stop.MIDDLE
        }
        if (pending.last().atMs - start < MAX_MS) return null
        // Hiç durak yok. En uzun aralıkta böl; konuşan orada biraz soluklanmıştır.
        val widest = (1 until pending.size)
            .filter { pending[it].startsWord() && pending[it].atMs - start in MIN_JOINED_MS..MAX_MS }
            .maxByOrNull(::gapBefore)
        return (widest ?: pending.size) to Stop.MIDDLE
    }

    /** [index]'teki kelimeyle öncekinin başları arasındaki süre. */
    private fun gapBefore(index: Int): Long {
        val last = pending[index - 1].atMs
        val next = pending[index].atMs
        return max(next - last, pauses.between(last, next) + WORD_MS)
    }

    /** [index]'teki kelimeyle yeni bir cümlecik başlıyor mu: "because…", "and we…" ama "bread and butter" değil. */
    private fun startsClause(index: Int): Boolean {
        val word = wordAt(index)
        if (word in CONJUNCTIONS) return true
        if (word !in COORDINATORS) return false
        val next = (index + 1 until pending.size).firstOrNull { pending[it].startsWord() } ?: return false
        return wordAt(next) in CLAUSE_STARTERS
    }

    /** Söz ne kadar kısaysa bölmek için o kadar uzun duraklama gerekir. */
    private fun isBreath(lengthMs: Long, pauseMs: Long) = when {
        lengthMs >= 2_000 -> pauseMs >= 400
        lengthMs >= 1_000 -> pauseMs >= 600
        else -> pauseMs >= 1_000
    }

    private fun take(count: Int, stop: Stop): Phrase? {
        val taken = pending.subList(0, count)
        val text = taken.joinToString("") { it.text }.trimStart { !it.isLetterOrDigit() && it !in OPENERS }.trimEnd()
        val phrase =
            if (text.none(Char::isLetterOrDigit)) null
            else Phrase(text, taken.first().atMs, taken.last().atMs + WORD_MS, stop)
        taken.clear()
        if (phrase != null) {
            unfinished = stop != Stop.SENTENCE
            longPauseTold = stop == Stop.COMMA
        }
        return phrase
    }

    /** "Dr." ya da "3." gibi, cümlenin bitmediği noktalar. */
    private fun isAbbreviation(index: Int): Boolean {
        if (!pending[index].text.trimEnd().endsWith('.')) return false
        val word = wordEndingAt(index).trimEnd('.')
        return word.length == 1 || word.lowercase() in ABBREVIATIONS || word.isNotEmpty() && word.all(Char::isDigit)
    }

    private fun wordEndingAt(index: Int): String {
        var from = index
        while (from > 0 && !pending[from].startsWord()) from--
        return pending.subList(from, index + 1).joinToString("") { it.text }.trim()
    }

    private fun wordAt(index: Int): String {
        var to = index + 1
        while (to < pending.size && !pending[to].startsWord()) to++
        return pending.subList(index, to).joinToString("") { it.text }.trim().lowercase().substringBefore('\'').trimEnd(',')
    }

    private fun Token.isWord() = text.any(Char::isLetterOrDigit)

    private fun Token.startsWord() = text.startsWith(' ') || text.firstOrNull()?.isUnspaced() == true

    /** Çince, Japonca ve Tayca kelimeleri boşlukla ayırmaz. */
    private fun Char.isUnspaced() = this in '\u3040'..'\u30FF' || this in '\u4E00'..'\u9FFF' || this in '\u0E00'..'\u0E7F'

    companion object {
        /** Tanıma, söylenenin en az bu kadar gerisinden gelir. */
        const val RECOGNITION_DELAY_MS = 250L

        /** Son kelime parçasının kendi uzunluğu; yalnızca başladığı an biliniyor. */
        private const val WORD_MS = 200L

        /** Kelimenin son parçası, söz bittikten en çok bu kadar sonra verilir. */
        private const val LATEST_WORD_MS = 200L

        /** Bu kadar sessizlik virgül yerine geçer. */
        private const val LONG_PAUSE_MS = 550L

        /** Bu kadar sessizlikten sonra cümlenin devamı beklenmez. */
        private const val SILENCE_MS = 2_000L
        private const val MIN_CLAUSE_MS = 1_500L
        private const val MIN_JOINED_MS = 2_300L
        private const val MAX_MS = 4_500L

        private const val SENTENCE_END = ".?!…。？！؟۔।"
        private const val CLAUSE_END = ",;:،؛、，"
        private const val OPENERS = "\"'“‘«¿¡$€£#"

        private val ABBREVIATIONS = setOf("mr", "mrs", "ms", "dr", "prof", "st", "vs", "etc", "hr", "fr", "sr")

        /** Yeni bir cümlecik başlatan bağlaçlar. Başka bir dilde sıradan bir kelime olanlar (Fransızca "car") yok. */
        private val CONJUNCTIONS = setOf(
            "but", "because", "when", "while", "if", "although", "then", "until", "unless",
            "aber", "weil", "wenn", "denn", "sondern", "während", "damit", "obwohl",
            "mais", "parce", "quand", "donc", "puisque", "lorsque",
            "pero", "porque", "cuando", "aunque", "mientras", "entonces",
            "però", "perché", "quando", "quindi", "mentre", "mas", "enquanto", "então",
            "но", "а", "потому", "когда", "если", "чтобы", "але", "бо", "коли", "якщо",
            "ale", "ponieważ", "kiedy", "jeśli", "maar", "omdat", "wanneer", "terwijl", "eftersom",
            "لكن", "ولكن", "لأن", "ثم", "إذا", "عندما", "بينما", "وهو", "وهي", "وقد",
            "लेकिन", "क्योंकि", "जब", "अगर",
        )

        /** "ve, ya da": yalnızca ardından bir zamir gelirse yeni cümlecik başlatır. */
        private val COORDINATORS = setOf("and", "or", "so", "und", "oder", "et", "ou", "e", "o", "y", "и", "или", "і", "або")

        private val CLAUSE_STARTERS = setOf(
            "i", "you", "he", "she", "it", "we", "they", "there", "then", "if", "when", "i'm",
            "ich", "du", "er", "sie", "es", "wir", "ihr", "dann",
            "je", "tu", "il", "elle", "on", "nous", "vous", "ils", "elles", "puis", "alors",
            "yo", "él", "ella", "nosotros", "ellos", "luego", "io", "lui", "lei", "noi", "loro", "poi",
            "eu", "você", "ele", "ela", "nós", "eles", "depois",
            "я", "ты", "он", "она", "оно", "мы", "вы", "они", "это", "потом", "ти", "він", "вона", "ми", "ви", "вони", "це",
        )
    }
}
