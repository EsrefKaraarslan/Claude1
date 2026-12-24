package com.turkcedinle

import android.content.Context
import androidx.core.content.edit

/** Telefonda, yalnızca bu uygulamanın okuyabildiği alanda saklanan ayarlar. */
class Settings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("ayarlar", Context.MODE_PRIVATE)

    var apiKey: String
        get() = prefs.getString("anahtar", "").orEmpty()
        set(value) = prefs.edit { putString("anahtar", value) }

    /** Türkçe konuşurken videonun sesini kıs. */
    var duck: Boolean
        get() = prefs.getBoolean("kis", true)
        set(value) = prefs.edit { putBoolean("kis", value) }

    var voice: Voice
        get() = Voice.entries.firstOrNull { it.name == prefs.getString("ses", null) } ?: Voice.SPEAKER
        set(value) = prefs.edit { putString("ses", value.name) }
}

/** [id] null ise Google, konuşan kişinin kendi sesine benzeyen bir ses üretir. */
enum class Voice(val id: String?, val label: Int) {
    SPEAKER(null, R.string.voice_speaker),
    KORE("Kore", R.string.voice_female),
    CHARON("Charon", R.string.voice_male);

    /** Linkle izlerken [speaker] (m1, f1…) için kullanılacak hazır ses. Aynı kişi hep aynı sesi alır. */
    fun reader(speaker: String): String {
        if (id != null) return id
        val voices = if (speaker.startsWith("f")) WOMEN else MEN
        val number = speaker.drop(1).toIntOrNull() ?: 1
        return voices[Math.floorMod(number - 1, voices.size)]
    }

    private companion object {
        val WOMEN = listOf("Kore", "Aoede", "Leda")
        val MEN = listOf("Charon", "Orus", "Puck")
    }
}
