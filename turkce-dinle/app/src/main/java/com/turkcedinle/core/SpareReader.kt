package com.turkcedinle.core

/**
 * Sözleri asıl sese, onun okuyamadıklarını [spare] sese okutur. Google'ın sesleri kısa sürede
 * düzelecek gibi değilse iş [last] sese, telefonun kendisine kalır.
 */
class SpareReader(
    private val main: Dubbing.Reader,
    private val spare: Dubbing.Reader,
    private val last: Dubbing.Reader,
    private val note: (String) -> Unit = {},
    /** Asıl ses artık hiç kullanılamıyor, sözleri [last] okuyor. */
    private val onLast: () -> Unit = {},
) : Dubbing.Reader {
    /** Asıl ses hiç kullanılamıyor; her seferinde yeniden denenmesi zaman kaybettirir. */
    private var broken: GoogleException? = null

    /** Okuyamayan yedek ses bu kadar istek boyunca denenmez; onu beklemek videoyu durdurabilir. */
    private var rest = 0

    override suspend fun read(lines: List<Line>, give: (Line, ByteArray?) -> Unit) {
        val left = lines.toMutableList()
        suspend fun ask(reader: Dubbing.Reader) = reader.read(left.toList()) { line, pcm ->
            if (pcm != null) {
                left -= line
                give(line, pcm)
            }
        }
        var failure = broken
        if (failure == null) {
            try {
                ask(main)
            } catch (e: GoogleException) {
                note("asıl ses okuyamadı: ${e.trouble.problem} ${e.trouble.reply}")
                failure = e
                if (e.trouble.problem.fatal) broken = e
            }
        }
        if (left.isEmpty()) return
        val passing = failure?.takeIf { it.trouble.problem in SOON }
        if (rest > 0) {
            rest--
        } else {
            try {
                ask(spare)
            } catch (e: GoogleException) {
                note("yedek ses okuyamadı: ${e.trouble.problem} ${e.trouble.reply}")
                if (e.trouble.problem == Problem.NETWORK) throw passing ?: e
                rest = if (e.trouble.problem.fatal) Int.MAX_VALUE else REST
            }
        }
        if (left.isEmpty()) return
        if (passing != null) throw passing // Asıl ses birazdan okuyabilir; ses boşuna değişmesin.
        if (broken != null) onLast()
        try {
            ask(last)
        } catch (e: GoogleException) {
            note("telefonun sesi okuyamadı: ${e.trouble.reply}")
            if (failure != null) throw failure
        }
        left.forEach { give(it, null) }
    }

    private companion object {
        /** Kısa sürede geçen sorunlar. */
        val SOON = Models.BUSY + Problem.NETWORK
        const val REST = 3
    }
}
