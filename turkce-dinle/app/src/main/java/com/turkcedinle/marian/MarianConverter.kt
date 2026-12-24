package com.turkcedinle.marian

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * Mozilla'nın modelini telefondaki motorun (ONNX Runtime) çalıştırabileceği dosyalara çevirir.
 *
 * Model iki bölümdür. Kodlayıcı cümleyi bir kez okuyup anlamını çıkarır. Çözücü o anlama
 * bakarak Türkçeyi parça parça yazar; her adımda bir parça seçer ve hücrelerine yazdıklarını
 * hatırlar. Sayılar 8 bit kalır, çarpımlar da 8 bitle yapılır.
 */
class MarianConverter(private val model: MarianFile) {
    private val width = model.width
    private val heads = model.heads
    private val part = width / heads

    fun convert(folder: File) {
        writeEmbeddings(File(folder, EMBEDDINGS))
        encoder().write(File(folder, ENCODER))
        decoder().write(File(folder, DECODER))
    }

    /** Başta parça sayısı, genişlik ve ölçek; ardından her parçanın sayıları. */
    private fun writeEmbeddings(file: File) {
        val matrix = model.embeddings()
        val header = ByteBuffer.allocate(EMBEDDINGS_HEADER).order(ByteOrder.LITTLE_ENDIAN)
        header.putInt(matrix.rows).putInt(matrix.columns).putFloat(matrix.scale)
        file.outputStream().use {
            it.write(header.array())
            it.write(matrix.values())
        }
    }

    private fun encoder() = OnnxWriter().apply {
        input("x", "s", width)
        var x = "x"
        for (layer in 1..model.encoderLayers) {
            val name = "encoder_l${layer}_self"
            val keys = turned(split(linear(x, "${name}_Wk", "${name}_bk")))
            val values = split(linear(x, "${name}_Wv", "${name}_bv"))
            x = attention(x, name, keys, values)
            x = feedForward(x, "encoder_l${layer}_ffn")
        }
        // Çözücünün cümleye bakarken kullanacakları değişmez; burada bir kez hesaplanır.
        for (layer in 1..model.decoderLayers) {
            val name = "decoder_l${layer}_context"
            turned(split(linear(x, "${name}_Wk", "${name}_bk")), result = "k$layer")
            split(linear(x, "${name}_Wv", "${name}_bv"), result = "v$layer")
            output("k$layer", heads, part, "s")
            output("v$layer", heads, "s", part)
        }
    }

    private fun decoder() = OnnxWriter().apply {
        input("x", 1, width)
        var x = "x"
        for (layer in 1..model.decoderLayers) {
            input("c$layer", 1, width)
            input("k$layer", heads, part, "s")
            input("v$layer", heads, "s", part)
            x = memory(x, layer)
            x = attention(x, "decoder_l${layer}_context", "k$layer", "v$layer")
            x = feedForward(x, "decoder_l${layer}_ffn")
            output("d$layer", 1, width)
        }
        val scores = linear(x, model.flippedEmbeddings(), "sozluk", "decoder_ff_logit_out_b")
        node("ArgMax", scores, result = "z", settings = mapOf("axis" to -1, "keepdims" to 0))
        wholeOutput("z", 1)
    }

    /** Hücre (SSRU): eskiyi ne kadar unutup yeniyi ne kadar alacağına kapısı karar verir. */
    private fun OnnxWriter.memory(x: String, layer: Int): String {
        val name = "decoder_l${layer}_rnn"
        val gate = node("Sigmoid", linear(x, "${name}_Wf", "${name}_bf"))
        val kept = node("Mul", gate, "c$layer")
        val fresh = node("Mul", node("Sub", number("bir", 1f), gate), linear(x, "${name}_W", null))
        val cell = node("Add", kept, fresh, result = "d$layer")
        return normalized(node("Add", x, node("Relu", cell)), "${name}_ffn")
    }

    /** Cümlenin hangi parçalarına ne kadar bakılacağını bulur ve onları toplar. */
    private fun OnnxWriter.attention(x: String, name: String, keys: String, values: String): String {
        val query = node("Mul", split(linear(x, "${name}_Wq", "${name}_bq")), number("oran", 1 / sqrt(part.toFloat())))
        val focus = node("Softmax", node("MatMul", query, keys), settings = mapOf("axis" to -1))
        val seen = node("Transpose", node("MatMul", focus, values), settings = mapOf("perm" to listOf(1, 0, 2)))
        val joined = node("Reshape", seen, shape(-1, width))
        return normalized(node("Add", x, linear(joined, "${name}_Wo", "${name}_bo")), "${name}_Wo")
    }

    private fun OnnxWriter.feedForward(x: String, name: String): String {
        val wide = node("Relu", linear(x, "${name}_W1", "${name}_b1"))
        return normalized(node("Add", x, linear(wide, "${name}_W2", "${name}_b2")), "${name}_ffn")
    }

    private fun OnnxWriter.normalized(x: String, name: String): String = node(
        "LayerNormalization",
        x, floats("${name}_ln_scale", model.vector("${name}_ln_scale")), floats("${name}_ln_bias", model.vector("${name}_ln_bias")),
        settings = mapOf("axis" to -1, "epsilon" to 1e-9f),
    )

    private fun OnnxWriter.linear(x: String, weights: String, bias: String?) = linear(x, model.weights(weights), weights, bias)

    private fun OnnxWriter.linear(x: String, matrix: MarianFile.Matrix, name: String, bias: String?): String {
        val from = arrayListOf(
            x,
            bytes(name, matrix.rows, matrix.columns, matrix.values),
            number("${name}_olcek", matrix.scale),
        )
        if (bias != null) from += listOf("", floats(bias, model.vector(bias)))
        return node("DynamicQuantizeMatMul", *from.toTypedArray(), domain = OnnxWriter.MICROSOFT)
    }

    /** Her başlığın payı ayrı satırlara ayrılır. */
    private fun OnnxWriter.split(x: String, result: String? = null): String =
        node("Transpose", node("Reshape", x, shape(-1, heads, part)), result = result, settings = mapOf("perm" to listOf(1, 0, 2)))

    private fun OnnxWriter.turned(x: String, result: String? = null): String =
        node("Transpose", x, result = result, settings = mapOf("perm" to listOf(0, 2, 1)))

    companion object {
        const val EMBEDDINGS = "anlam.bin"
        const val ENCODER = "kodlayici.onnx"
        const val DECODER = "cozucu.onnx"
        const val EMBEDDINGS_HEADER = 12
    }
}
