package com.turkcedinle.core

/** Sırada bekleyen Türkçe sesin uzunluğuna göre çalma hızı. */
object PlaybackPace {
    fun speedFor(backlogMs: Int): Float = when {
        backlogMs < 2_500 -> 1f
        backlogMs < 5_000 -> 1.1f
        backlogMs < 9_000 -> 1.2f
        else -> 1.35f
    }
}
