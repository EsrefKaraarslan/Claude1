package com.turkcedinle.marian

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.channels.FileChannel
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt

/** Bir dilden öbürüne çeviren model. [folder]'da [MarianConverter]'ın dosyaları ve sözlük durur. */
class Marian(folder: File) : AutoCloseable {
    private val vocabulary = SentencePiece(File(folder, VOCABULARY).readBytes())
    private val embeddings = RandomAccessFile(File(folder, MarianConverter.EMBEDDINGS), "r").use {
        it.channel.map(FileChannel.MapMode.READ_ONLY, 0, it.length())
    }.order(ByteOrder.LITTLE_ENDIAN)
    private val width = embeddings.getInt(4)
    private val scale = embeddings.getFloat(8) * sqrt(width.toFloat())

    /** Parçanın cümledeki yerini anlatan dalgaların sıklıkları. */
    private val waves = (width / 2).let { n -> FloatArray(n) { exp(-it * ln(10_000f) / (n - 1)) } }

    private val environment = OrtEnvironment.getEnvironment()
    private val encoder = open(File(folder, MarianConverter.ENCODER))
    private val decoder = open(File(folder, MarianConverter.DECODER))
    private val layers = decoder.outputNames.size - 1

    private fun open(file: File): OrtSession = OrtSession.SessionOptions().use {
        it.setIntraOpNumThreads(1)
        environment.createSession(file.path, it)
    }

    /** Bir ya da birkaç cümleyi çevirir. Model tek cümleyle eğitildiği için her biri ayrı çevrilir. */
    fun translate(text: String): String = Sentences.split(text).joinToString(" ", transform = ::translateSentence)

    private fun translateSentence(sentence: String): String {
        val source = vocabulary.encode(sentence)
        if (source.isEmpty()) return ""
        val length = minOf(source.size, LONGEST) + 1
        val x = floats(length * width)
        for (i in 0 until length) x.describe(i, if (i < length - 1) source[i] else END, i)
        return tensor(x, length).use { input ->
            encoder.run(mapOf("x" to input)).use { meaning -> vocabulary.decode(write(meaning, 2 * length + 10)) }
        }
    }

    /** Parçaları birer birer seçer. */
    private fun write(meaning: OrtSession.Result, most: Int): List<Int> {
        val written = ArrayList<Int>()
        val x = floats(width)
        val start = floats(width)
        tensor(x, 1).use { input ->
            tensor(start, 1).use { empty ->
                var previous: OrtSession.Result? = null
                try {
                    while (written.size < most) {
                        // İlk adımda önceki parça yoktur.
                        x.describe(0, written.lastOrNull(), written.size)
                        val inputs = HashMap<String, OnnxTensor>()
                        inputs["x"] = input
                        for (layer in 1..layers) {
                            inputs["c$layer"] = previous?.tensor("d$layer") ?: empty
                            inputs["k$layer"] = meaning.tensor("k$layer")
                            inputs["v$layer"] = meaning.tensor("v$layer")
                        }
                        val next = decoder.run(inputs)
                        previous?.close()
                        previous = next
                        val piece = next.tensor("z").longBuffer.get(0).toInt()
                        if (piece == END) break
                        written += piece
                    }
                } finally {
                    previous?.close()
                }
            }
        }
        return written
    }

    /** Parçanın anlamını ve cümledeki [place]'ini tek satırda birleştirir. */
    private fun FloatBuffer.describe(row: Int, piece: Int?, place: Int) {
        val at = row * width
        val from = MarianConverter.EMBEDDINGS_HEADER + (piece ?: 0) * width
        for (i in 0 until width) {
            val half = width / 2
            val angle = place * waves[i % half]
            val meaning = if (piece == null) 0f else embeddings.get(from + i) * scale
            put(at + i, meaning + if (i < half) sin(angle) else cos(angle))
        }
    }

    private fun floats(size: Int): FloatBuffer =
        ByteBuffer.allocateDirect(size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()

    private fun tensor(values: FloatBuffer, rows: Int) =
        OnnxTensor.createTensor(environment, values, longArrayOf(rows.toLong(), width.toLong()))

    private fun OrtSession.Result.tensor(name: String) = get(name).get() as OnnxTensor

    override fun close() {
        decoder.close()
        encoder.close()
    }

    companion object {
        const val VOCABULARY = "sozluk.spm"
        private const val END = 0

        /** Bundan uzun cümle konuşmada olmaz; olursa baştan bu kadarı çevrilir. */
        private const val LONGEST = 160
    }
}
