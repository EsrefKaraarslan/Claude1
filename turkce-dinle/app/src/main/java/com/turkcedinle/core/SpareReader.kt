package com.turkcedinle.core

/** Sözü asıl sese, o okuyamazsa [spare] sese okutur. */
class SpareReader(
    private val main: Dubbing.Reader,
    private val spare: Dubbing.Reader,
    private val note: (String) -> Unit = {},
) : Dubbing.Reader {
    /** Asıl ses hiç kullanılamıyor; her sözde yeniden denenmesi zaman kaybettirir. */
    private var broken: GoogleException? = null

    override suspend fun read(line: Line): ByteArray? {
        var failure = broken
        if (failure == null) {
            try {
                main.read(line)?.let { return it }
            } catch (e: GoogleException) {
                note("asıl ses okuyamadı: ${e.trouble.problem} ${e.trouble.reply}")
                failure = e
                if (e.trouble.problem.fatal) broken = e
            }
        }
        return try {
            spare.read(line)
        } catch (e: GoogleException) {
            note("yedek ses okuyamadı: ${e.trouble.problem} ${e.trouble.reply}")
            when {
                failure == null && e.trouble.problem.fatal -> null // İkisi de bu sözü okuyamıyor, öbür sözler sürsün.
                failure == null || failure.trouble.problem.fatal -> throw e
                else -> throw failure
            }
        }
    }
}
