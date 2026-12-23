package com.turkcedinle

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.projection.MediaProjection
import android.os.Process
import android.util.Log
import com.turkcedinle.core.Pcm
import com.turkcedinle.core.Protocol

/** Telefonda çalan sesi (mikrofonu değil) 100 ms'lik parçalar hâlinde alır. */
class PlaybackCapture(
    private val projection: MediaProjection,
    private val onChunk: (pcm: ByteArray, peak: Int) -> Unit,
    private val onError: () -> Unit,
) {
    @Volatile
    private var running = false
    private var thread: Thread? = null

    fun start(): Boolean {
        // Çoğu telefon doğrudan 16 kHz verir. Vermeyenlerde 48 kHz alıp biz dönüştürüyoruz.
        val (record, rate) = open(Protocol.INPUT_RATE, AudioFormat.CHANNEL_IN_MONO)?.let { it to Protocol.INPUT_RATE }
            ?: open(48_000, AudioFormat.CHANNEL_IN_STEREO)?.let { it to 48_000 }
            ?: return false
        running = true
        thread = Thread({ loop(record, rate) }, "capture").apply { start() }
        return true
    }

    fun stop() {
        running = false
        thread?.join(500)
        thread = null
    }

    @SuppressLint("MissingPermission") // StartActivity izin almadan servisi başlatmaz.
    private fun open(rate: Int, channels: Int): AudioRecord? = try {
        val config = AudioPlaybackCaptureConfiguration.Builder(projection)
            .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
            .addMatchingUsage(AudioAttributes.USAGE_GAME)
            .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
            .excludeUid(Process.myUid()) // Kendi Türkçe sesimizi yeniden çevirmeyelim.
            .build()
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(rate)
            .setChannelMask(channels)
            .build()
        val minimum = AudioRecord.getMinBufferSize(rate, channels, AudioFormat.ENCODING_PCM_16BIT)
        val record = AudioRecord.Builder()
            .setAudioFormat(format)
            .setBufferSizeInBytes(maxOf(minimum, rate * 2)) // en az 0,5 sn
            .setAudioPlaybackCaptureConfig(config)
            .build()
        record.startRecording()
        if (record.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
            record
        } else {
            record.release()
            null
        }
    } catch (e: RuntimeException) {
        // Android'in reddetme biçimi telefona göre değişiyor; hepsinde sıradaki biçim denenir.
        Log.w("PlaybackCapture", "$rate Hz açılamadı", e)
        null
    }

    private fun loop(record: AudioRecord, rate: Int) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        val raw = ByteArray(if (rate == Protocol.INPUT_RATE) Protocol.CHUNK_BYTES else rate / 10 * 4)
        var failed = false
        while (running) {
            var filled = 0
            while (running && filled < raw.size) {
                val n = record.read(raw, filled, raw.size - filled)
                if (n < 0) {
                    failed = true
                    running = false
                } else {
                    filled += n
                }
            }
            if (filled < raw.size) break
            val pcm = if (rate == Protocol.INPUT_RATE) raw.copyOf() else Pcm.stereo48kToMono16k(raw)
            onChunk(pcm, Pcm.peak(pcm))
        }
        runCatching { record.stop() }
        record.release()
        if (failed) onError()
    }
}
