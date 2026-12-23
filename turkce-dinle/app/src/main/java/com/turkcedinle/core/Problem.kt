package com.turkcedinle.core

/** Kullanıcıya gösterilecek sorunlar. [fatal] olanlarda yeniden denemek işe yaramaz. */
enum class Problem(val fatal: Boolean) {
    KEY_INVALID(true),
    KEY_NOT_ACTIVE_YET(false),
    VERIFICATION_NEEDED(true),
    REGION(true),
    MODEL_GONE(true),
    REJECTED(true),
    QUOTA(false),
    SERVER(false),
    NETWORK(false),
}

/** Google'ın hata kodlarını ve mesajlarını [Problem] türüne çevirir. */
object ProblemMapper {

    /** HTTP yanıtları: anahtar denemesi ve WebSocket el sıkışması. */
    fun fromHttp(code: Int, body: String): Problem = fromText(body) ?: when (code) {
        400 -> Problem.REJECTED
        401 -> Problem.KEY_NOT_ACTIVE_YET
        403 -> Problem.KEY_INVALID
        404 -> Problem.MODEL_GONE
        429 -> Problem.QUOTA
        else -> Problem.SERVER
    }

    /**
     * WebSocket kapanışları. `null`, sorun olmadığı anlamına gelir: ya biz kapattık
     * ya da sunucu uzun sessizlik nedeniyle kapattı.
     */
    fun fromClose(code: Int, reason: String): Problem? {
        if (code == 1000 || reason.contains("inactivity", ignoreCase = true)) return null
        fromText(reason)?.let { return it }
        return when (code) {
            1007 -> Problem.REJECTED
            else -> Problem.SERVER
        }
    }

    private fun fromText(text: String): Problem? {
        fun has(vararg needles: String) = needles.any { text.contains(it, ignoreCase = true) }
        return when {
            has("VERIFICATION_REQUIRED", "verification needed") -> Problem.VERIFICATION_NEEDED
            has("API key not valid", "API_KEY_INVALID", "API key expired", "reported as leaked") -> Problem.KEY_INVALID
            has("UNAUTHENTICATED") -> Problem.KEY_NOT_ACTIVE_YET
            has("location is not supported", "region") -> Problem.REGION
            has("RESOURCE_EXHAUSTED", "quota", "rate limit") -> Problem.QUOTA
            has("is not found", "NOT_FOUND") -> Problem.MODEL_GONE
            has("PERMISSION_DENIED", "Permission denied") -> Problem.KEY_INVALID
            else -> null
        }
    }
}
