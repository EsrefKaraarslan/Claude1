package com.turkcedinle

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.projection.MediaProjection
import android.os.Process
import android.util.Log
import com.turkcedinle.core.Pcm
import com.turkcedinle.core.Protocol

/**
 * Telefonda çalan sesi (mikrofonu değil) 100 ms'lik parçalar hâlinde alır.
 * Kaydın açılması yavaş telefonlarda uzun sürebildiği için o da kendi iş parçacığındadır.
 */
class PlaybackCapture(
    private val projection: MediaProjection,
    private val onChunk: (pcm: ByteArray, peak: Int) -> Unit,
    private val onError: () -> Unit,
) {
    @Volatile
    private var running = false
    private var thread: Thread? = null

    fun start() {
        running = true
        thread = Thread(::run, "capture").apply { start() }
    }

    fun stop() {
        running = false
        thread?.join(500)
        thread = null
    }

    private fun run() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        // Çoğu telefon doğrudan 16 kHz verir. Vermeyenlerde 48 kHz alıp biz dönüştürüyoruz.
        val direct = open(Protocol.INPUT_RATE, AudioFormat.CHANNEL_IN_MONO)
        val record = direct ?: open(48_000, AudioFormat.CHANNEL_IN_STEREO)
        val finished = record != null && read(record, convert = direct == null)
        record?.runCatching { stop() }
        record?.release()
        if (!finished) onError()
    }

    /** Durdurulana kadar okur. Kayıt kendiliğinden koparsa false döner. */
    private fun read(record: AudioRecord, convert: Boolean): Boolean {
        val raw = ByteArray(if (convert) 48_000 / 10 * 4 else Protocol.CHUNK_BYTES)
        while (true) {
            var filled = 0
            while (filled < raw.size) {
                if (!running) return true
                val n = record.read(raw, filled, raw.size - filled)
                if (n < 0) return !running
                filled += n
            }
            val pcm = if (convert) Pcm.stereo48kToMono16k(raw) else raw.copyOf()
            onChunk(pcm, Pcm.peak(pcm))
        }
    }

    @SuppressLint("MissingPermission") // StartActivity izin almadan servisi başlatmaz.
    private fun open(rate: Int, channels: Int): AudioRecord? = try {
        val config = AudioPlaybackCaptureConfiguration.Builder(projection)
            .apply { Ducker.CAPTURED_USAGES.forEach(::addMatchingUsage) }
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
}
