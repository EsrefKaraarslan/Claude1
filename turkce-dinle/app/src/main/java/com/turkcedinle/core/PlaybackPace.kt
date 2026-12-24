package com.turkcedinle.core

import kotlin.math.roundToInt

/**
 * Türkçe sesin ne hızla çalınacağını belirler.
 *
 * Google Türkçeyi çalınabileceğinden hızlı ve parça parça gönderiyor, Türkçesi de çoğu zaman
 * daha uzun sürüyor. Bekleyen ses arttıkça hız artar ve ara kapanır. Hiçbir söz atlanmaz.
 */
class PlaybackPace {
    private var speed = NORMAL

    /** Bekleyen ses buna inince doğal hıza dönülür; devamı gelmeden tükenip kelime bölünmesin. */
    private var reserveMs = MIN_RESERVE_MS

    /**
     * Sıradaki 100 ms'lik dilimin hızı.
     * [waitingMs]: çalınmayı bekleyen Türkçe sesin doğal hızdaki süresi.
     */
    fun speedFor(waitingMs: Int): Float {
        reserveMs = (reserveMs - 0.5f).coerceAtLeast(MIN_RESERVE_MS)
        val behindMs = (waitingMs - maxOf(COMFORTABLE_MS, reserveMs + 500)).coerceAtLeast(0f)
        val wanted = (NORMAL + CATCH_UP * behindMs / 1_000).coerceAtMost(MAX)
        speed += (wanted - speed) * 0.04f // Hız cümlenin ortasında zıplamasın, iki üç saniyede değişsin.
        val lasting = 1 + 0.6f * (waitingMs - reserveMs).coerceAtLeast(0f) / 1_000
        return (minOf(speed, lasting) * 20).roundToInt() / 20f
    }

    /** Geride kalınca duraklar kısalır; sırada bir şey yoksa sessizlik de olduğu gibi çalınır. */
    fun longestPauseMs(waitingMs: Int): Int = when {
        waitingMs > COMFORTABLE_MS -> 180
        waitingMs > COMFORTABLE_MS * 0.7f -> 500
        else -> Int.MAX_VALUE
    }

    /**
     * Çalınacak ses bitmişken yenisi geldi. Devam etmeden önce ne kadar beklenecek?
     * [midWord]: ses kelimenin ortasında tükenmişti, yani internetten yavaş yavaş geliyor.
     * O zaman bir süre daha büyük pay bırakılır. Ses toplu geliyorsa hiç beklenmez.
     */
    fun headStartMs(waitingMs: Int, midWord: Boolean): Int {
        if (midWord) reserveMs = (reserveMs + 300).coerceAtMost(MAX_RESERVE_MS)
        if (reserveMs == MIN_RESERVE_MS) return 0
        return (reserveMs - waitingMs).toInt().coerceIn(0, if (midWord) 300 else 500)
    }

    /** Uzun bir sessizlik oldu; sıradaki söz normal hızda başlar. */
    fun rest() {
        speed = NORMAL
    }

    companion object {
        /** Geride değilken de doğal hızdan biraz hızlı. */
        const val NORMAL = 1.15f

        /** Bundan hızlısı anlaşılmaz olmaya başlıyor. */
        const val MAX = 1.8f

        /** Yeni gelen bir cümle zaten bu kadar bekler; fazlası geride kalmaktır. */
        private const val COMFORTABLE_MS = 1_000f

        /** Geride kalınan her saniye için hıza eklenen pay. */
        private const val CATCH_UP = 0.12f
        private const val MIN_RESERVE_MS = 200f
        private const val MAX_RESERVE_MS = 1_500f
    }
}
