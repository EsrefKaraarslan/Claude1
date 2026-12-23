package com.turkcedinle

import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.PlaybackParams
import android.os.Build
import android.os.Process
import android.util.Log
import com.turkcedinle.core.PlaybackPace
import com.turkcedinle.core.Protocol
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** Gelen Türkçe sesi sırayla çalar, çalarken videonun sesini kısar. */
class TurkishPlayer(
    private val audio: AudioManager,
    private val duckEnabled: () -> Boolean,
    private val onSpeaking: (Boolean) -> Unit,
    private val onError: () -> Unit,
) {
    private val queue = LinkedBlockingQueue<ByteArray>()
    private val queuedBytes = AtomicInteger()

    @Volatile
    private var running = false
    private var thread: Thread? = null

    fun start() {
        running = true
        thread = Thread(::run, "turkish-player").apply { start() }
    }

    fun play(pcm: ByteArray) {
        queuedBytes.addAndGet(pcm.size)
        queue += pcm
    }

    fun stop() {
        running = false
        thread?.interrupt()
        thread?.join(500)
        thread = null
    }

    private fun run() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        val duck = Duck()
        var track: AudioTrack? = null
        try {
            track = createTrack()
            loop(track, duck)
        } catch (_: InterruptedException) {
            // stop() çağrıldı.
        } catch (e: RuntimeException) {
            Log.e("TurkishPlayer", "ses çalınamadı", e)
            onError()
        } finally {
            duck.release()
            track?.runCatching { pause(); flush() }
            track?.release()
        }
    }

    private fun loop(track: AudioTrack, duck: Duck) {
        val silence = ByteArray(track.bufferSizeInFrames * 2)
        var speaking = false
        var gaps = 0
        var speed = 1f
        while (running) {
            val pcm = if (speaking) queue.poll(GAP_MS, TimeUnit.MILLISECONDS) else queue.take()
            if (pcm == null) {
                gaps++
                // Android tampon dolmadan çalmaya başlamıyor. "Evet" gibi kısa sözler
                // takılı kalmasın diye arkasına sessizlik ekleniyor.
                if (gaps == 1) write(track, silence)
                if (gaps == GAPS_UNTIL_QUIET) {
                    speaking = false
                    track.pause()
                    track.flush()
                    duck.release()
                    onSpeaking(false)
                }
                continue
            }
            gaps = 0
            if (!speaking) {
                speaking = true
                track.play()
                onSpeaking(true)
            }
            duck.hold()

            // Türkçe çeviri çoğu zaman daha uzundur; geride kalınca biraz hızlan.
            val wanted = PlaybackPace.speedFor(queuedBytes.get() / BYTES_PER_MS)
            if (wanted != speed) {
                speed = wanted
                track.runCatching { playbackParams = PlaybackParams().setSpeed(speed).setPitch(1f) }
            }
            write(track, pcm)
            queuedBytes.addAndGet(-pcm.size)
        }
    }

    /** Durdur'a basınca hemen susabilmek için küçük dilimler hâlinde yazar. */
    private fun write(track: AudioTrack, pcm: ByteArray) {
        var offset = 0
        while (running && offset < pcm.size) {
            val written = track.write(pcm, offset, minOf(BYTES_PER_MS * 100, pcm.size - offset))
            if (written <= 0) return
            offset += written
        }
    }

    private fun createTrack(): AudioTrack {
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(Protocol.OUTPUT_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .setAllowedCapturePolicy(AudioAttributes.ALLOW_CAPTURE_BY_NONE)
            .build()
        val minimum = AudioTrack.getMinBufferSize(
            Protocol.OUTPUT_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
        )
        val track = AudioTrack.Builder()
            .setAudioFormat(format)
            .setAudioAttributes(attributes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(maxOf(minimum * 2, BYTES_PER_MS * 500))
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            track.setStartThresholdInFrames(Protocol.OUTPUT_RATE / 5) // 0,2 sn birikince başla
        }
        return track
    }

    /**
     * Videonun sesini kısmak için Android'in "üstüne konuşma" odağını kullanır
     * (navigasyon uygulamaları gibi). Videonun kendisi durmaz.
     */
    private inner class Duck {
        @Volatile
        private var held = false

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

        fun hold() {
            if (!duckEnabled()) return release()
            if (!held) held = audio.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }

        fun release() {
            if (held) audio.abandonAudioFocusRequest(request)
            held = false
        }
    }

    private companion object {
        const val BYTES_PER_MS = Protocol.OUTPUT_RATE * 2 / 1000
        const val GAP_MS = 250L
        /** 2,5 saniye Türkçe ses gelmezse videonun sesini geri aç. Kısa tutulursa ses inip çıkar. */
        const val GAPS_UNTIL_QUIET = 10
    }
}
