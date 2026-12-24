package com.turkcedinle.marian

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Çeviri modelinin sözlüğü. Model kelimeleri değil, sık geçen kelime parçalarını tanır;
 * bu sınıf metni en olası parçalara böler ve modelin verdiği parçaları metne çevirir.
 * SentencePiece'in "unigram" yöntemiyle birebir aynı sonucu verir.
 */
class SentencePiece(model: ByteArray) {
    private val pieces = ArrayList<String>(32_000)
    private val scores = ArrayList<Float>(32_000)
    private val types = ArrayList<Int>(32_000)
    private val normalizer: Normalizer
    private val byText: HashMap<String, Int>
    private val longest: Int
    private val unknown: Int
    private val unknownScore: Double

    /** Sözlükte olmayan harfler baytlarıyla yazılır. Sözlük bunu desteklemiyorsa boş. */
    private val byByte = HashMap<Int, Int>()

    init {
        var charsmap = ByteArray(0)
        val reader = ProtoReader(model)
        while (true) {
            when (reader.next()) {
                0 -> break
                1 -> addPiece(reader.message())
                3 -> charsmap = readCharsmap(reader.message())
                else -> reader.skip()
            }
        }
        normalizer = Normalizer(charsmap)
        byText = HashMap(pieces.size * 2)
        for ((id, piece) in pieces.withIndex()) {
            when (types[id]) {
                NORMAL, USER_DEFINED -> byText[piece] = id
                BYTE -> byByte[byteOf(piece)] = id
            }
        }
        longest = byText.keys.maxOf { it.length }
        unknown = types.indexOf(UNKNOWN)
        unknownScore = (pieces.indices.filter { types[it] == NORMAL }.minOf { scores[it] } - UNKNOWN_PENALTY).toDouble()
    }

    private fun addPiece(message: ProtoReader) {
        var text = ""
        var score = 0f
        var type = NORMAL
        while (true) {
            when (message.next()) {
                0 -> break
                1 -> text = message.text()
                2 -> score = message.float()
                3 -> type = message.number().toInt()
                else -> message.skip()
            }
        }
        pieces += text
        scores += score
        types += type
    }

    private fun readCharsmap(message: ProtoReader): ByteArray {
        var charsmap = ByteArray(0)
        while (true) {
            when (message.next()) {
                0 -> return charsmap
                2 -> charsmap = message.bytes()
                else -> message.skip()
            }
        }
    }

    /** Metnin en olası parçalarının numaraları. */
    fun encode(text: String): IntArray {
        val clean = normalizer.normalize(text)
        // Her konum için oraya varan en iyi yol: puanı, son parçası ve o parçanın başı.
        val best = FloatArray(clean.length + 1)
        val piece = IntArray(clean.length + 1)
        val from = IntArray(clean.length + 1) { -1 }
        fun offer(start: Int, end: Int, id: Int, score: Double) {
            val total = score + best[start]
            if (from[end] >= 0 && total <= best[end]) return
            best[end] = total.toFloat()
            piece[end] = id
            from[end] = start
        }
        var start = 0
        while (start < clean.length) {
            val single = start + Character.charCount(clean.codePointAt(start))
            var known = false
            for (end in single..minOf(start + longest, clean.length)) {
                val id = byText[clean.substring(start, end)] ?: continue
                offer(start, end, id, if (types[id] == USER_DEFINED) -0.1 else scores[id].toDouble())
                if (end == single) known = true
            }
            if (!known) offer(start, single, unknown, unknownScore)
            start = single
        }
        val reversed = ArrayList<Int>()
        var end = clean.length
        while (end > 0) {
            val begin = from[end]
            if (piece[end] != unknown) {
                reversed += piece[end]
            } else if (byByte.isEmpty()) {
                if (reversed.lastOrNull() != unknown) reversed += unknown
            } else {
                clean.substring(begin, end).toByteArray().reversed().forEach { reversed += byByte.getValue(it.toInt() and 0xFF) }
            }
            end = begin
        }
        return IntArray(reversed.size) { reversed[reversed.lastIndex - it] }
    }

    fun decode(ids: List<Int>): String {
        val out = ByteArrayOutputStream()
        for (id in ids) {
            when (types[id]) {
                NORMAL, USER_DEFINED -> out.write(pieces[id].toByteArray())
                BYTE -> out.write(byteOf(pieces[id]))
            }
        }
        return out.toByteArray().decodeToString().replace(SPACE, ' ').trim()
    }

    /** "<0x4F>" -> 0x4F */
    private fun byteOf(piece: String) = piece.substring(3, 5).toInt(16)

    /**
     * Metni sözlüğün beklediği yazıma getirir: geniş harfler, bitişik işaretler, fazla
     * boşluklar... Kurallar sözlüğün içinde, "darts" ağacı olarak durur.
     */
    private class Normalizer(charsmap: ByteArray) {
        private val tree: IntArray
        private val texts: ByteArray

        init {
            if (charsmap.isEmpty()) {
                tree = IntArray(0)
                texts = ByteArray(0)
            } else {
                val input = ByteBuffer.wrap(charsmap).order(ByteOrder.LITTLE_ENDIAN)
                tree = IntArray(input.int / 4) { input.int }
                texts = ByteArray(input.remaining()).also(input::get)
            }
        }

        fun normalize(text: String): String {
            val input = text.toByteArray()
            val out = ByteArrayOutputStream(input.size + 8)
            var at = 0
            var afterSpace = true
            while (at < input.size) {
                val rule = longestRule(input, at)
                var from = if (rule >= 0) (rule ushr 32).toInt() else at
                val source = if (rule >= 0) texts else input
                val length = if (rule >= 0) (rule and 0xFFFF_FFFF).toInt() else letterLength(input, at)
                val to = if (rule >= 0) from + texts.lengthAt(from) else at + length
                while (afterSpace && from < to && source[from] == BLANK) from++
                if (from < to) {
                    out.write(source, from, to - from)
                    afterSpace = source[to - 1] == BLANK
                }
                at += length
            }
            val clean = out.toByteArray().decodeToString().trimEnd(' ')
            return if (clean.isEmpty()) "" else SPACE + clean.replace(' ', SPACE)
        }

        /** Eşleşen en uzun kural: üst yarısı karşılığının yeri, alt yarısı uzunluğu. Yoksa -1. */
        private fun longestRule(input: ByteArray, start: Int): Long {
            if (tree.isEmpty()) return -1
            var found = -1L
            var node = offset(tree[0])
            for (at in start until input.size) {
                val letter = input[at].toInt() and 0xFF
                node = node xor letter
                val unit = tree[node]
                if (unit and (1 shl 31 or 0xFF) != letter) break
                node = node xor offset(unit)
                if (unit ushr 8 and 1 == 1) {
                    found = (tree[node] and Int.MAX_VALUE).toLong() shl 32 or (at - start + 1).toLong()
                }
            }
            return found
        }

        private fun offset(unit: Int) = unit ushr 10 shl (unit and (1 shl 9) ushr 6)

        private fun ByteArray.lengthAt(from: Int): Int {
            var to = from
            while (this[to] != 0.toByte()) to++
            return to - from
        }

        private fun letterLength(input: ByteArray, at: Int): Int {
            val length = when (input[at].toInt() and 0xFF) {
                in 0xF0..0xFF -> 4
                in 0xE0..0xEF -> 3
                in 0xC0..0xDF -> 2
                else -> 1
            }
            return minOf(length, input.size - at)
        }
    }

    private companion object {
        /** Sözlük, kelime başlarını bu işaretle gösterir. */
        const val SPACE = '\u2581'
        const val BLANK = ' '.code.toByte()
        const val UNKNOWN_PENALTY = 10f

        const val NORMAL = 1
        const val UNKNOWN = 2
        const val USER_DEFINED = 4
        const val BYTE = 6
    }
}
