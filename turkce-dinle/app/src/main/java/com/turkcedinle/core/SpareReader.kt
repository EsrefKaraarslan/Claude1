package com.turkcedinle.core

/** Sözleri asıl sese, onun okuyamadıklarını [spare] sese okutur. */
class SpareReader(
    private val main: Dubbing.Reader,
    private val spare: Dubbing.Reader,
    private val note: (String) -> Unit = {},
) : Dubbing.Reader {
    /** Asıl ses hiç kullanılamıyor; her seferinde yeniden denenmesi zaman kaybettirir. */
    private var broken: GoogleException? = null

    override suspend fun read(lines: List<Line>, give: (Line, ByteArray?) -> Unit) {
        val left = lines.toMutableList()
        var failure = broken
        if (failure == null) {
            try {
                main.read(lines) { line, pcm ->
                    if (pcm != null) {
                        left -= line
                        give(line, pcm)
                    }
                }
            } catch (e: GoogleException) {
                note("asıl ses okuyamadı: ${e.trouble.problem} ${e.trouble.reply}")
                failure = e
                if (e.trouble.problem.fatal) broken = e
            }
        }
        if (left.isEmpty()) return
        try {
            spare.read(left.toList()) { line, pcm ->
                left -= line
                give(line, pcm)
            }
        } catch (e: GoogleException) {
            note("yedek ses okuyamadı: ${e.trouble.problem} ${e.trouble.reply}")
            val hopeless = e.trouble.problem.fatal
            when {
                // Asıl ses öbür sözleri okuyabiliyor; yalnız bunlar atlansın.
                failure == null -> if (hopeless) left.forEach { give(it, null) } else throw e
                hopeless || !failure.trouble.problem.fatal -> throw failure
                else -> throw e
            }
        }
    }
}
