package com.turkcedinle

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.PlaybackParams
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.util.Log
import com.turkcedinle.core.PauseTrimmer
import com.turkcedinle.core.PlaybackPace
import com.turkcedinle.core.Protocol
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Gelen Türkçe sesi sırayla çalar, çalarken [ducker] ile videonun sesini kısar.
 * Türkçe geride kaldıkça [PlaybackPace] ile hızlanıp arayı kapatır.
 */
class TurkishPlayer(
    private val ducker: Ducker,
    private val onSpeaking: (Boolean) -> Unit,
    private val onError: () -> Unit,
) {
    private val queue = LinkedBlockingQueue<ByteArray>()
    private val queuedBytes = AtomicInteger()

    /** Son play()'den beri yazılan örnek sayısı. */
    private var written = 0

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
        var track: AudioTrack? = null
        try {
            track = createTrack()
            loop(track)
        } catch (_: InterruptedException) {
            // stop() çağrıldı.
        } catch (e: RuntimeException) {
            Log.e("TurkishPlayer", "ses çalınamadı", e)
            onError()
        } finally {
            ducker.release()
            track?.runCatching { pause(); flush() }
            track?.release()
        }
    }

    private fun loop(track: AudioTrack) {
        val pace = PlaybackPace()
        val pauses = PauseTrimmer(Protocol.OUTPUT_RATE)
        // Android, tampon bu kadar dolmadan çalmaya başlamıyor.
        val startsAt =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) track.startThresholdInFrames else track.bufferSizeInFrames
        var settled = 0 // Son boşluğa kadar yazılan
        var endsAt = 0L // Yazılan sesin biteceği an
        var speaking = false
        var gaps = 0
        var speed = 1f
        while (running) {
            val pcm = if (speaking) queue.poll(GAP_MS, TimeUnit.MILLISECONDS) else queue.take()
            if (pcm == null) {
                gaps++
                // "Evet" gibi kısa sözler takılı kalmasın diye eksik, sessizlikle tamamlanır.
                // Gereğinden uzun sessizlik sıradaki cümleyi geciktirirdi.
                val fresh = written - settled
                if (fresh in 1 until startsAt) write(track, ByteArray((startsAt - fresh) * 2))
                settled = written
                if (gaps == GAPS_UNTIL_QUIET) {
                    speaking = false
                    track.pause()
                    track.flush()
                    ducker.release()
                    onSpeaking(false)
                }
                continue
            }
            gaps = 0
            if (!speaking) {
                speaking = true
                written = 0
                settled = 0
                pace.rest()
                track.play()
                onSpeaking(true)
            }
            if (bufferedMs(track) < 30) {
                val midWord = pauses.endsInSpeech && SystemClock.elapsedRealtime() - endsAt < 400
                write(track, ByteArray(pace.headStartMs(queuedMs(), midWord) * BYTES_PER_MS))
            }
            ducker.hold()

            // Hız uzun bir parçanın ortasında da güncellensin diye küçük dilimlerle yazılır.
            for (from in pcm.indices step SLICE_BYTES) {
                val waiting = queuedMs() + bufferedMs(track)
                val wanted = pace.speedFor(waiting)
                if (wanted != speed) {
                    // Kulaklık bağlanınca tampon bu hıza yetmeyebilir; eski hızda sürer, sonraki dilimde yine denenir.
                    track.runCatching { playbackParams = PlaybackParams().setSpeed(wanted).setPitch(1f) }
                        .onSuccess { speed = wanted }
                }
                val slice = pcm.copyOfRange(from, minOf(from + SLICE_BYTES, pcm.size))
                write(track, pauses.add(slice, pace.longestPauseMs(waiting)))
                queuedBytes.addAndGet(-slice.size)
            }
            endsAt = SystemClock.elapsedRealtime() + (bufferedMs(track) / speed).toLong()
        }
    }

    private fun queuedMs() = queuedBytes.get() / BYTES_PER_MS

    /** Android'e verilmiş ama henüz çalınmamış sesin doğal hızdaki süresi. */
    private fun bufferedMs(track: AudioTrack) =
        (written - track.playbackHeadPosition).coerceIn(0, track.bufferSizeInFrames) * 2 / BYTES_PER_MS

    /** Durdur'a basınca hemen susabilmek için küçük dilimler hâlinde yazar. */
    private fun write(track: AudioTrack, pcm: ByteArray) {
        var offset = 0
        while (running && offset < pcm.size) {
            val count = track.write(pcm, offset, minOf(SLICE_BYTES, pcm.size - offset))
            if (count <= 0) return
            offset += count
            written += count / 2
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
            // Hızlı çalarken tampon da o kadar çabuk boşalır; küçük tamponla Android hızlanmaya izin vermiyor.
            .setBufferSizeInBytes(maxOf(minimum * 3, BYTES_PER_MS * 500))
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            track.setStartThresholdInFrames(Protocol.OUTPUT_RATE / 5) // 0,2 sn birikince başla
        }
        return track
    }

    private companion object {
        const val BYTES_PER_MS = Protocol.OUTPUT_RATE * 2 / 1000
        const val SLICE_BYTES = BYTES_PER_MS * 100
        const val GAP_MS = 250L
        /** 2,5 saniye Türkçe ses gelmezse videonun sesini geri aç. Kısa tutulursa ses inip çıkar. */
        const val GAPS_UNTIL_QUIET = 10
    }
}
