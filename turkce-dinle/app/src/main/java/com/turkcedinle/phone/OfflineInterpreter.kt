package com.turkcedinle.phone

import com.google.android.gms.tasks.Tasks
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.turkcedinle.core.Interpreter
import com.turkcedinle.core.Problem
import com.turkcedinle.core.ProblemException
import com.turkcedinle.core.SpokenLanguage
import com.turkcedinle.core.Translation
import com.turkcedinle.marian.LanguagePack
import com.turkcedinle.marian.LanguagePacks
import com.turkcedinle.marian.Marian
import java.io.IOException
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * Mozilla'nın çeviri modellerini telefonda çalıştırır. Bir dilin paketi (13-33 MB) o dilde
 * ilk konuşma duyulduğunda bir kez iner; o sırada [onPack]'e dilin kodu, bitince null verilir.
 */
class OfflineInterpreter(private val packs: LanguagePacks, private val onPack: (String?) -> Unit) : Interpreter {
    private val identifier = LanguageIdentification.getClient()
    private val spoken = SpokenLanguage { it == TURKISH || it == ENGLISH || LanguagePack.toEnglish(it) != null }
    private val toTurkish = open(LanguagePack.ENGLISH_TO_TURKISH)

    /** Dinlenen dilin modeli. Bellek dolmasın diye yalnızca sonuncusu açık durur. */
    private var toEnglish: Pair<String, Marian>? = null

    override fun translate(text: String): Translation? {
        val language = spoken.of(text, identify(text)) ?: ENGLISH
        if (language == TURKISH) return null
        val english = if (language == ENGLISH) text else toEnglish(language).translate(text)
        return Translation(english, toTurkish.translate(english).ifEmpty { return null })
    }

    private fun toEnglish(language: String): Marian {
        toEnglish?.let { (loaded, model) ->
            if (loaded == language) return model
            toEnglish = null
            model.close()
        }
        return open(LanguagePack.toEnglish(language)!!).also { toEnglish = language to it }
    }

    private fun open(pack: LanguagePack): Marian {
        if (!packs.has(pack)) fetch(pack)
        return packs.open(pack)
    }

    private fun fetch(pack: LanguagePack) {
        onPack(pack.from)
        var offlineSince = 0L
        try {
            lateinit var stop: () -> Unit
            val downloader = packs.downloader(pack) {
                val now = System.nanoTime()
                if (!it.offline) offlineSince = 0 else if (offlineSince == 0L) offlineSince = now
                if (it.offline && now - offlineSince > OFFLINE_NS) stop()
            }
            stop = downloader::stop
            downloader.run()
            packs.install(pack)
        } catch (e: IOException) {
            throw ProblemException(Problem.LANGUAGE_PACK, e)
        } catch (e: InterruptedException) {
            if (offlineSince != 0L) throw ProblemException(Problem.LANGUAGE_PACK, e)
            throw e
        } finally {
            onPack(null)
        }
    }

    private fun identify(text: String): String? = try {
        Tasks.await(identifier.identifyLanguage(text), IDENTIFY_S, TimeUnit.SECONDS)
    } catch (_: ExecutionException) {
        null
    } catch (_: TimeoutException) {
        null
    }

    override fun close() {
        toEnglish?.second?.close()
        toTurkish.close()
        identifier.close()
    }

    private companion object {
        const val TURKISH = "tr"
        const val ENGLISH = "en"
        const val IDENTIFY_S = 5L
        const val OFFLINE_NS = 60_000_000_000L
    }
}
