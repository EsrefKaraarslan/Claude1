package com.turkcedinle

import com.turkcedinle.core.Problem
import com.turkcedinle.core.Trouble
import kotlinx.coroutines.flow.MutableStateFlow

enum class Phase { OFF, WAITING, CONNECTING, LIVE, RETRYING, FAILED }

/** Servisin durumu; ekran, bildirim ve hızlı ayar düğmesi bunu izler. */
data class LiveState(
    val phase: Phase = Phase.OFF,
    val trouble: Trouble? = null,
    /** 0..1 arası, videodan gelen sesin seviyesi. */
    val level: Float = 0f,
    /** Türkçe ses çalıyor. */
    val speaking: Boolean = false,
    /** Ses çalıyor ama bize sessizlik geliyor: uygulama sesini paylaşmıyor. */
    val blocked: Boolean = false,
) {
    val running: Boolean get() = phase != Phase.OFF && phase != Phase.FAILED

    /** Durumun bir cümlelik karşılığı. */
    fun status(): Int = when (phase) {
        Phase.OFF, Phase.FAILED -> R.string.status_off
        Phase.WAITING -> R.string.status_waiting
        Phase.CONNECTING, Phase.RETRYING -> R.string.status_connecting
        Phase.LIVE -> if (speaking) R.string.status_speaking else R.string.status_live
    }

    /** Kullanıcının bilmesi gereken bir sorun varsa metni. */
    fun warning(): Int? = trouble?.problem?.message() ?: R.string.status_blocked.takeIf { blocked }

    companion object {
        val flow = MutableStateFlow(LiveState())
    }
}

fun Problem.message(): Int = when (this) {
    Problem.KEY_INVALID, Problem.DENIED -> R.string.problem_key_invalid
    Problem.KEY_NOT_ACTIVE_YET -> R.string.problem_key_not_active
    Problem.VERIFICATION_NEEDED -> R.string.problem_verification
    Problem.REGION -> R.string.problem_region
    Problem.MODEL_GONE -> R.string.problem_model_gone
    Problem.REJECTED -> R.string.problem_rejected
    Problem.QUOTA -> R.string.problem_quota
    Problem.QUOTA_TODAY -> R.string.problem_quota_today
    Problem.BLOCKED -> R.string.problem_blocked
    Problem.SERVER -> R.string.problem_server
    Problem.NETWORK -> R.string.problem_network
    Problem.LONG_SILENCE -> R.string.problem_long_silence
}
