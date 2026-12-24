package com.turkcedinle.marian

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Protobuf iletisi yazar. ONNX dosyaları bu biçimdedir. */
internal class ProtoWriter {
    private val out = ByteArrayOutputStream()

    fun number(field: Int, value: Long) {
        varint(field.toLong() shl 3)
        varint(value)
    }

    fun float(field: Int, value: Float) {
        varint(field.toLong() shl 3 or 5)
        val bits = value.toRawBits()
        for (shift in 0..24 step 8) out.write(bits ushr shift)
    }

    fun text(field: Int, value: String) = bytes(field, value.toByteArray())

    fun bytes(field: Int, value: ByteArray) {
        header(field, value.size)
        out.write(value)
    }

    fun message(field: Int, build: ProtoWriter.() -> Unit) = bytes(field, ProtoWriter().apply(build).toByteArray())

    /** Ardından [size] bayt gelecek bir alanın başı. */
    fun header(field: Int, size: Int) {
        varint(field.toLong() shl 3 or 2)
        varint(size.toLong())
    }

    fun toByteArray(): ByteArray = out.toByteArray()

    private fun varint(value: Long) {
        var rest = value
        while (rest and 0x7FL.inv() != 0L) {
            out.write((rest and 0x7F or 0x80).toInt())
            rest = rest ushr 7
        }
        out.write(rest.toInt())
    }
}

/** Protobuf iletisi okur. SentencePiece sözlükleri bu biçimdedir. */
internal class ProtoReader(bytes: ByteBuffer) {
    constructor(bytes: ByteArray) : this(ByteBuffer.wrap(bytes))

    private val input = bytes.slice().order(ByteOrder.LITTLE_ENDIAN)
    private var wire = 0

    /** Sıradaki alanın numarası; ileti bittiyse 0. */
    fun next(): Int {
        if (!input.hasRemaining()) return 0
        val tag = number()
        wire = (tag and 7).toInt()
        return (tag ushr 3).toInt()
    }

    fun number(): Long {
        var value = 0L
        var shift = 0
        while (true) {
            val b = input.get().toLong()
            value = value or (b and 0x7F shl shift)
            if (b >= 0) return value
            shift += 7
        }
    }

    fun float(): Float = input.float

    fun bytes(): ByteArray = ByteArray(number().toInt()).also(input::get)

    fun text(): String = bytes().decodeToString()

    fun message() = ProtoReader(bytes())

    fun skip() {
        when (wire) {
            0 -> number()
            1 -> input.position(input.position() + 8)
            2 -> number().toInt().let { input.position(input.position() + it) }
            5 -> input.position(input.position() + 4)
            else -> error("bilinmeyen protobuf alanı: $wire")
        }
    }
}
