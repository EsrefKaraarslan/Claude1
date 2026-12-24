package com.turkcedinle.core

/**
 * Google her modele ayrı ücretsiz sınırlar koyuyor, yoğun modeli de bazen yanıtlamıyor.
 * İstek yerine gelene kadar listedeki modeller sırayla denenir. Bugünkü sınırı dolan ya da
 * isteği hiç kabul etmeyen model bir daha denenmez.
 */
class Models(private vararg val names: String) {
    private val gone = HashSet<String>()
    private var lastGone = GoogleException(Trouble(Problem.MODEL_GONE))

    /** [begun], yanıtın bir kısmı geldi demektir; o zaman aynı istek başka modele yinelenmez. */
    suspend fun <T> use(begun: () -> Boolean = { false }, block: suspend (model: String) -> T): T {
        var busy: GoogleException? = null
        for (name in names.filter { it !in gone }) {
            try {
                return block(name)
            } catch (e: GoogleException) {
                when (e.trouble.problem) {
                    in USED_UP -> {
                        gone += name
                        lastGone = e
                    }

                    in BUSY -> if (busy == null || (e.retryAfterMs ?: 0) < (busy.retryAfterMs ?: 0)) busy = e
                    else -> throw e
                }
                if (begun()) break
            }
        }
        if (busy != null) throw busy
        if (gone.size < names.size) throw GoogleException(Trouble(Problem.SERVER, lastGone.trouble.reply))
        throw lastGone
    }

    private companion object {
        val USED_UP = setOf(Problem.QUOTA_TODAY, Problem.MODEL_GONE, Problem.REJECTED)
        val BUSY = setOf(Problem.QUOTA, Problem.SERVER)
    }
}
