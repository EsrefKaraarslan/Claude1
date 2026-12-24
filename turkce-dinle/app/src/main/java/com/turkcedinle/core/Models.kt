package com.turkcedinle.core

/**
 * Google her modele ayrı bir günlük ücretsiz sınır koyuyor. Sınırı dolan ya da hizmetten
 * kaldırılan modelin yerine listedeki sıradaki kullanılır.
 */
class Models(private vararg val names: String) {
    private var current = 0

    suspend fun <T> use(block: suspend (model: String) -> T): T {
        while (true) {
            val tried = current
            try {
                return block(names[tried])
            } catch (e: GoogleException) {
                if (e.trouble.problem !in USED_UP || tried == names.lastIndex) throw e
                current = maxOf(current, tried + 1)
            }
        }
    }

    private companion object {
        val USED_UP = setOf(Problem.QUOTA_TODAY, Problem.MODEL_GONE)
    }
}
