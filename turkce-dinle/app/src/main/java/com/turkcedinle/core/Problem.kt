package com.turkcedinle.core

import org.json.JSONObject

/** Kullanıcıya gösterilecek sorunlar. [fatal] olanlar çeviriyi durdurur, ötekilerde yeniden denenir. */
enum class Problem(val fatal: Boolean) {
    KEY_INVALID(true),
    KEY_NOT_ACTIVE_YET(false),
    VERIFICATION_NEEDED(true),
    REGION(true),
    MODEL_GONE(true),
    REJECTED(true),
    QUOTA(false),
    QUOTA_TODAY(true),
    BLOCKED(false),
    SERVER(false),
    NETWORK(false),
    LONG_SILENCE(true),
}

/** Bir sorun ve varsa Google'ın yanıtı. Yanıt, kullanıcı yardım isterken nedeni bulmaya yarar. */
data class Trouble(val problem: Problem, val reply: String = "")

/** Google'ın hata kodlarını ve mesajlarını [Problem] türüne çevirir. */
object ProblemMapper {

    /** HTTP yanıtları: anahtar denemesi ve WebSocket el sıkışması. */
    fun fromHttp(code: Int, body: String): Trouble {
        val problem = fromText(body) ?: when (code) {
            400 -> Problem.REJECTED
            401 -> Problem.KEY_NOT_ACTIVE_YET
            403 -> Problem.KEY_INVALID
            404 -> Problem.MODEL_GONE
            429 -> Problem.QUOTA
            else -> Problem.SERVER
        }
        val message = runCatching { JSONObject(body).getJSONObject("error").getString("message") }
        return Trouble(problem, reply(code, message.getOrDefault("")))
    }

    /**
     * WebSocket kapanışları. `null`, sorun olmadığı anlamına gelir: ya biz kapattık
     * ya da sunucu uzun sessizlik nedeniyle kapattı.
     */
    fun fromClose(code: Int, reason: String): Trouble? {
        if (code == 1000 || reason.contains("inactivity", ignoreCase = true)) return null
        val problem = fromText(reason) ?: if (code == 1007) Problem.REJECTED else Problem.SERVER
        return Trouble(problem, reply(code, reason))
    }

    fun reply(code: Int, text: String): String = "$code $text".trim().take(200)

    private fun fromText(text: String): Problem? {
        fun has(vararg needles: String) = needles.any { text.contains(it, ignoreCase = true) }
        return when {
            has("VERIFICATION_REQUIRED", "verification needed") -> Problem.VERIFICATION_NEEDED
            has("API key not valid", "API_KEY_INVALID", "API key expired", "reported as leaked") -> Problem.KEY_INVALID
            has("UNAUTHENTICATED") -> Problem.KEY_NOT_ACTIVE_YET
            has("location is not supported", "region") -> Problem.REGION
            has("quota_exceeded", "PerDay", "per day") -> Problem.QUOTA_TODAY
            has("RESOURCE_EXHAUSTED", "quota", "rate limit") -> Problem.QUOTA
            has("is not found", "NOT_FOUND") -> Problem.MODEL_GONE
            has("PERMISSION_DENIED", "Permission denied") -> Problem.KEY_INVALID
            else -> null
        }
    }
}
