package com.turkcedinle.phone

import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineRecognizer
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig
import com.k2fsa.sherpa.onnx.OnlineStream
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig
import com.turkcedinle.core.Ears
import com.turkcedinle.core.Token
import java.io.File
import java.util.concurrent.Semaphore

/**
 * Konuşmayı telefonun içinde yazıya çevirir. Dili kendisi anlar. Bellekte yaklaşık 1 GB
 * tuttuğu için aynı anda iki tane açılmaz; yenisi, öncekinin kapanmasını bekler.
 */
class SherpaEars(folder: File, threads: Int) : Ears {
    init {
        SINGLE.acquire()
    }

    private val recognizer = try {
        load(folder, threads)
    } catch (e: Throwable) {
        SINGLE.release()
        throw e
    }
    private var stream = open()
    private var startMs = 0L
    private var seen = 0

    override fun hear(samples: ShortArray): List<Token>? {
        stream.acceptWaveform(FloatArray(samples.size) { samples[it] / 32_768f }, RATE)
        if (!recognizer.isReady(stream)) return null
        while (recognizer.isReady(stream)) recognizer.decode(stream)
        val result = recognizer.getResult(stream)
        val fresh = (seen until result.tokens.size).map {
            Token(result.tokens[it], startMs + (result.timestamps[it] * 1_000).toLong())
        }
        seen = result.tokens.size
        return fresh
    }

    override fun restart(atMs: Long) {
        stream.release()
        stream = open()
        startMs = atMs
        seen = 0
    }

    override fun close() {
        stream.release()
        recognizer.release()
        SINGLE.release()
    }

    private fun open(): OnlineStream = recognizer.createStream().apply { setOption("language", "auto") }

    private companion object {
        const val RATE = 16_000
        val SINGLE = Semaphore(1)

        fun load(folder: File, threads: Int) = OnlineRecognizer(
            null,
            OnlineRecognizerConfig(
                featConfig = FeatureConfig(sampleRate = RATE, featureDim = 80, dither = 0f),
                modelConfig = OnlineModelConfig(
                    transducer = OnlineTransducerModelConfig(
                        encoder = File(folder, "encoder.int8.onnx").path,
                        decoder = File(folder, "decoder.int8.onnx").path,
                        joiner = File(folder, "joiner.int8.onnx").path,
                    ),
                    tokens = File(folder, "tokens.txt").path,
                    numThreads = threads,
                ),
                enableEndpoint = false,
                decodingMethod = "greedy_search",
            ),
        )
    }
}
