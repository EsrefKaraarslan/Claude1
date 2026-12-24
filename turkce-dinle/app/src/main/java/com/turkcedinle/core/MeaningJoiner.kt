package com.turkcedinle.core

import com.turkcedinle.core.Turkish.Ending

/** Söylenecek parça ve Türkçesi. */
data class Translated(val phrase: Phrase, val turkish: String)

/**
 * Parçaları anlamları tamamlanana kadar birleştirir. Türkçesi yarım kalan parça (yüklemi
 * daha söylenmemiş olan) söylenmez; devamı gelince ikisi birlikte yeniden çevrilir. Kelime
 * kelime değil, anlaşılır en kısa parçalar hâlinde çeviri böyle elde edilir.
 */
class MeaningJoiner(private val translate: (String) -> Translation?) {
    private var held: Translation? = null
    private var waiting: Phrase? = null

    /**
     * Sıradaki [piece]'i ekler, söylenecek bir şey oluştuysa verir. [moreReady]: devamı
     * şimdiden hazır, yani bu parçayı tek başına çevirmeye gerek yok.
     */
    fun add(piece: Phrase, moreReady: Boolean = false): Translated? {
        val before = waiting
        if (piece.text.isEmpty()) {
            // Önceki parçanın durağı sonradan belli oldu; çevirisi elde duruyor.
            return finish(before?.copy(stop = piece.stop) ?: return null, held ?: return null)
        }
        val phrase = before?.plus(piece) ?: piece
        clear()
        if (moreReady && phrase.isOpen()) {
            waiting = phrase
            return null
        }
        return finish(phrase, translate(phrase.text) ?: return null)
    }

    /** Video [heardMs]'ye kadar dinlendi, devamı gelmedi: çok geride kalınacaksa eldekini verir. */
    fun giveUp(heardMs: Long): Translated? {
        val phrase = waiting ?: return null
        val translation = held ?: return null
        if (heardMs - phrase.startMs < PATIENCE_MS || English.isCutOff(translation.english)) return null
        clear()
        return Translated(phrase, translation.turkish)
    }

    fun clear() {
        waiting = null
        held = null
    }

    private fun finish(phrase: Phrase, translation: Translation): Translated? {
        clear()
        if (!phrase.isOpen() || isMeaningful(translation, phrase)) return Translated(phrase, translation.turkish)
        waiting = phrase
        held = translation
        return null
    }

    private fun Phrase.isOpen() = stop != Stop.SENTENCE && durationMs < MAX_HELD_MS

    private fun isMeaningful(translation: Translation, phrase: Phrase): Boolean {
        val stop = phrase.stop
        if (stop == Stop.COMMA && phrase.durationMs >= FREE_CLAUSE_MS) return true
        if (stop == Stop.MIDDLE && English.isCutOff(translation.english)) return false
        return when (Turkish.endingOf(translation.turkish)) {
            Ending.PREDICATE, Ending.SUBORDINATE -> true
            Ending.POSTPOSITION -> stop == Stop.COMMA
            Ending.OPEN -> English.statesWhatIs(translation.english)
        }
    }

    private companion object {
        /** Sözün başından bu kadar sonra, devamı hâlâ gelmediyse eldeki söylenir. */
        const val PATIENCE_MS = 7_000L

        /** Anlamı tamamlanmasa da bundan uzun beklenmez. */
        const val MAX_HELD_MS = 5_500L

        /** Virgülle ayrılan bu uzunlukta bir söz, yüklemi olmasa da kendi başına anlaşılır. */
        const val FREE_CLAUSE_MS = 2_000L
    }
}
