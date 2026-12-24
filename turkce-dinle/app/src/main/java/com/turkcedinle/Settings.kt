package com.turkcedinle

import android.content.Context
import androidx.core.content.edit

/** Telefonda, yalnızca bu uygulamanın okuyabildiği alanda saklanan ayarlar. */
class Settings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("ayarlar", Context.MODE_PRIVATE)

    init {
        // İlk sürüm Google anahtarı saklıyordu; artık gerekmiyor.
        if (prefs.contains("anahtar")) prefs.edit { remove("anahtar").remove("ses") }
    }

    /** Türkçe konuşurken videonun sesini kıs. */
    var duck: Boolean
        get() = prefs.getBoolean("kis", true)
        set(value) = prefs.edit { putBoolean("kis", value) }

    /** Konuşma tanımanın kullanacağı işlemci çekirdeği. 0: kurulum bitmedi. */
    var threads: Int
        get() = prefs.getInt("cekirdek", 0)
        set(value) = prefs.edit { putInt("cekirdek", value) }

    /** Bir saniyelik sesin kaç saniyede işlendiği. 1'e yaklaşırsa telefon yetişemez. */
    var load: Float
        get() = prefs.getFloat("yuk", 0f)
        set(value) = prefs.edit { putFloat("yuk", value) }
}
