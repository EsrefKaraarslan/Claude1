package com.turkcedinle

import android.content.res.Resources
import com.turkcedinle.core.PhoneTranslator
import com.turkcedinle.core.Problem
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Locale

enum class Phase { OFF, PREPARING, WAITING, LIVE, TOO_SLOW, FAILED }

/** Servisin durumu; ekran, bildirim ve hızlı ayar düğmesi bunu izler. */
data class LiveState(
    val phase: Phase = Phase.OFF,
    val problem: Problem? = null,
    /** 0..1 arası, videodan gelen sesin seviyesi. */
    val level: Float = 0f,
    /** Türkçe ses çalıyor. */
    val speaking: Boolean = false,
    /** Ses çalıyor ama bize sessizlik geliyor: uygulama sesini paylaşmıyor. */
    val blocked: Boolean = false,
    /** İnmekte olan çeviri paketinin dil kodu. */
    val pack: String? = null,
    /** Son çevrilen cümle. */
    val line: PhoneTranslator.Line? = null,
) {
    val running: Boolean get() = phase != Phase.OFF && phase != Phase.FAILED

    /** Durumun bir cümlelik karşılığı. */
    fun status(resources: Resources): String = when {
        pack != null -> resources.getString(R.string.status_pack, Locale.forLanguageTag(pack).getDisplayLanguage(TURKISH))
        else -> resources.getString(
            when (phase) {
                Phase.OFF, Phase.FAILED -> R.string.status_off
                Phase.PREPARING -> R.string.status_preparing
                Phase.WAITING -> R.string.status_waiting
                Phase.LIVE, Phase.TOO_SLOW -> if (speaking) R.string.status_speaking else R.string.status_live
            },
        )
    }

    /** Kullanıcının bilmesi gereken bir sorun varsa metni. */
    fun warning(): Int? = when {
        problem != null -> problem.message()
        blocked -> R.string.status_blocked
        phase == Phase.TOO_SLOW -> R.string.status_too_slow
        else -> null
    }

    companion object {
        val flow = MutableStateFlow(LiveState())
        private val TURKISH = Locale.forLanguageTag("tr")
    }
}

fun Problem.message(): Int = when (this) {
    Problem.MODEL_MISSING -> R.string.problem_model_missing
    Problem.NO_TURKISH_VOICE -> R.string.problem_no_voice
    Problem.LANGUAGE_PACK -> R.string.problem_language_pack
    Problem.AUDIO -> R.string.problem_audio
    Problem.LONG_SILENCE -> R.string.problem_long_silence
    Problem.UNEXPECTED -> R.string.problem_unexpected
}
