package com.turkcedinle.marian

import java.io.File
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** ONNX dosyası yazar: hesabın adımları ([node]) ve içindeki sabit sayılar. */
internal class OnnxWriter {
    private class Constant(val header: ByteArray, val size: Int, val values: () -> ByteArray)

    private val nodes = ArrayList<ByteArray>()
    private val constants = LinkedHashMap<String, Constant>()
    private val inputs = ArrayList<ByteArray>()
    private val outputs = ArrayList<ByteArray>()
    private var count = 0

    /** Bir hesap adımı ekler, sonucunun adını verir. [result] verilmezse adı kendisi bulur. */
    fun node(
        op: String,
        vararg from: String,
        result: String? = null,
        domain: String = "",
        settings: Map<String, Any> = emptyMap(),
    ): String {
        val name = result ?: "ara${++count}"
        nodes += ProtoWriter().apply {
            from.forEach { text(1, it) }
            text(2, name)
            text(4, op)
            for ((key, value) in settings) message(5) { setting(key, value) }
            if (domain.isNotEmpty()) text(7, domain)
        }.toByteArray()
        return name
    }

    private fun ProtoWriter.setting(key: String, value: Any) {
        text(1, key)
        when (value) {
            is Float -> { float(2, value); number(20, 1) }
            is Int -> { number(3, value.toLong()); number(20, 2) }
            is List<*> -> { value.forEach { number(8, (it as Int).toLong()) }; number(20, 7) }
            else -> error("desteklenmeyen ayar: $key")
        }
    }

    fun floats(name: String, values: FloatArray, scalar: Boolean = false): String =
        constant(name, FLOAT, if (scalar) emptyList() else listOf(values.size), values.size * 4) {
            littleEndian(values.size * 4).apply { asFloatBuffer().put(values) }.array()
        }

    fun number(name: String, value: Float): String = floats(name, floatArrayOf(value), scalar = true)

    /** Yeniden biçimleme adımlarının istediği boyutlar. */
    fun shape(vararg dims: Int): String = constant("boyut_${dims.joinToString("_")}", INT64, listOf(dims.size), dims.size * 8) {
        littleEndian(dims.size * 8).apply { dims.forEach { putLong(it.toLong()) } }.array()
    }

    fun bytes(name: String, rows: Int, columns: Int, values: () -> ByteArray): String =
        constant(name, INT8, listOf(rows, columns), rows * columns, values)

    private fun constant(name: String, type: Int, dims: List<Int>, size: Int, values: () -> ByteArray): String {
        constants.getOrPut(name) {
            val header = ProtoWriter().apply {
                dims.forEach { number(1, it.toLong()) }
                number(2, type.toLong())
                text(8, name)
                header(9, size)
            }
            Constant(header.toByteArray(), size, values)
        }
        return name
    }

    /** [dims]: sayı ya da değişken boyutun adı. */
    fun input(name: String, vararg dims: Any) = inputs.add(value(name, FLOAT, dims))

    fun output(name: String, vararg dims: Any) = outputs.add(value(name, FLOAT, dims))

    fun wholeOutput(name: String, vararg dims: Any) = outputs.add(value(name, INT64, dims))

    private fun value(name: String, type: Int, dims: Array<out Any>) = ProtoWriter().apply {
        text(1, name)
        message(2) {
            message(1) {
                number(1, type.toLong())
                message(2) {
                    for (dim in dims) message(1) { if (dim is Int) number(1, dim.toLong()) else text(2, dim.toString()) }
                }
            }
        }
    }.toByteArray()

    /** Büyük matrisler belleğe hep birden alınmaz, sırayla yazılır. */
    fun write(file: File) {
        val body = ProtoWriter().apply {
            nodes.forEach { bytes(1, it) }
            text(2, "ceviri")
            inputs.forEach { bytes(11, it) }
            outputs.forEach { bytes(12, it) }
        }.toByteArray()
        val tables = constants.values.map { ProtoWriter().apply { header(5, it.header.size + it.size) }.toByteArray() to it }
        val size = body.size + tables.sumOf { (start, table) -> start.size + table.header.size + table.size }
        file.outputStream().buffered().use { out ->
            out.write(
                ProtoWriter().apply {
                    number(1, IR_VERSION)
                    message(8) { number(2, OPSET) }
                    message(8) { text(1, MICROSOFT); number(2, 1) }
                    header(7, size)
                }.toByteArray(),
            )
            out.write(body)
            for ((start, table) in tables) {
                out.write(start)
                out.write(table.header)
                out.writeAll(table)
            }
        }
    }

    private fun OutputStream.writeAll(table: Constant) {
        val values = table.values()
        check(values.size == table.size) { "boyut tutmuyor" }
        write(values)
    }

    private fun littleEndian(size: Int): ByteBuffer = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN)

    companion object {
        /** ONNX Runtime'ın kendi eklediği hızlı adımlar. */
        const val MICROSOFT = "com.microsoft"
        private const val IR_VERSION = 8L
        private const val OPSET = 17L
        private const val FLOAT = 1
        private const val INT8 = 3
        private const val INT64 = 7
    }
}
