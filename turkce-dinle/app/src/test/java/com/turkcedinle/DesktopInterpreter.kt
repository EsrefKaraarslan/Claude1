package com.turkcedinle

import com.turkcedinle.core.Interpreter
import com.turkcedinle.core.Translation
import com.turkcedinle.marian.LanguagePack
import com.turkcedinle.marian.LanguagePacks
import com.turkcedinle.marian.Marian
import java.io.File

/** Uygulamanın çeviricisi, dili tahmin eden Android parçası olmadan. Eksik paketleri indirir. */
class DesktopInterpreter(root: File, private val language: String) : Interpreter {
    private val packs = LanguagePacks(root)
    private val toTurkish = open(LanguagePack.ENGLISH_TO_TURKISH)
    private val toEnglish = LanguagePack.toEnglish(language)?.let(::open)

    override fun translate(text: String): Translation {
        val english = toEnglish?.translate(text) ?: text
        return Translation(english, toTurkish.translate(english))
    }

    private fun open(pack: LanguagePack): Marian {
        if (!packs.has(pack)) {
            packs.downloader(pack) {}.run()
            packs.install(pack)
        }
        return packs.open(pack)
    }

    override fun close() {
        toEnglish?.close()
        toTurkish.close()
    }
}
