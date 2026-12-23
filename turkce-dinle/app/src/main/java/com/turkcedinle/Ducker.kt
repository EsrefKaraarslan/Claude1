package com.turkcedinle

import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.SystemClock

/**
 * Türkçe konuşurken videonun sesini kısar. Bunun için Android'in "üstüne konuşma"
 * odağını kullanır (navigasyon uygulamaları gibi); sesi kısan sistemin kendisidir.
 *
 * Bazı içeriklerde oynatıcı kısılmak yerine durur: YouTube podcast bölümlerinde böyle
 * yapıyor. O zaman video her cümlede duraklardı. Bunu fark edince odağı bırakır, video
 * sürer ve bir süre kısmayı denemez.
 *
 * [hold] ve [release] aynı iş parçacığından çağrılmalıdır.
 */
class Ducker(
    private val audio: AudioManager,
    private val enabled: () -> Boolean,
) {
    @Volatile
    private var held = false
    private var checkAt = 0L
    private var avoidUntil = 0L

    private val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
        )
        // Yeni bir video başlarsa odak elimizden gider; sonraki cümlede yeniden isteriz.
        .setOnAudioFocusChangeListener { change -> if (change < 0) held = false }
        .build()

    /** Türkçe ses çalarken düzenli çağrılır. */
    fun hold() {
        val now = SystemClock.elapsedRealtime()
        if (!enabled() || now < avoidUntil) return release()
        if (!held) {
            checkAt = if (videoPlaying()) now + REACTION_MS else 0L
            held = audio.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else if (checkAt != 0L && now >= checkAt) {
            checkAt = 0L
            if (!videoPlaying()) {
                avoidUntil = now + AVOID_MS
                release()
            }
        }
    }

    fun release() {
        if (held) audio.abandonAudioFocusRequest(request)
        held = false
    }

    /** Sesi alınabilen bir oynatıcı çalıyor mu? Kendi sesimiz alınamaz olarak işaretlidir, sayılmaz. */
    private fun videoPlaying() = audio.activePlaybackConfigurations.any {
        it.audioAttributes.allowedCapturePolicy != AudioAttributes.ALLOW_CAPTURE_BY_NONE &&
            it.audioAttributes.usage in CAPTURED_USAGES
    }

    companion object {
        /** Çevrilen ses türleri: video, oyun ve türünü belirtmeyenler. */
        val CAPTURED_USAGES =
            listOf(AudioAttributes.USAGE_MEDIA, AudioAttributes.USAGE_GAME, AudioAttributes.USAGE_UNKNOWN)

        /** Oynatıcının durması için tanınan süre. */
        private const val REACTION_MS = 700L
        private const val AVOID_MS = 5 * 60_000L
    }
}
